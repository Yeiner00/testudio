package io.github.yeiner00.testudio

import io.github.yeiner00.testudio.data.model.QuestionType
import io.github.yeiner00.testudio.domain.DeckAuthoringGuide
import io.github.yeiner00.testudio.domain.DeckReviewer
import io.github.yeiner00.testudio.domain.JsonDeckImporter
import io.github.yeiner00.testudio.domain.looksLikeDeckJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeckReviewTest {

    private fun singleChoice(prompt: String, options: List<String>, correct: Int, unit: String = "U1") =
        """{ "type": "single_choice", "unit": "$unit", "prompt": "$prompt",
            "options": [${options.joinToString(",") { "\"$it\"" }}], "correctIndex": $correct,
            "explanation": "Porque sí." }"""

    private fun deck(vararg questions: String, units: String = """[{ "name": "U1", "intro": "Idea" }]""") =
        """{ "title": "T", "units": $units, "questions": [${questions.joinToString(",")}] }"""

    private fun review(json: String) = DeckReviewer.review(JsonDeckImporter.parseDeck(json).getOrThrow())

    @Test
    fun sampleTemplateHasNoWarnings() {
        val result = review(JsonDeckImporter.SAMPLE_TEMPLATE_JSON)
        assertEquals(4, result.questionCount)
        assertEquals(listOf("Organelos", "Material genético"), result.units)
        assertEquals(2, result.unitsWithIntro)
        assertEquals(mapOf(1 to 1, 2 to 2, 3 to 1), result.levelCounts)
        assertEquals(2, result.typeCounts[QuestionType.SINGLE_CHOICE])
        assertTrue(result.warnings.toString(), result.warnings.isEmpty())
    }

    @Test
    fun flagsCorrectAnswerThatIsAlwaysTheLongest() {
        val questions = (1..4).map {
            singleChoice("Pregunta $it", listOf("Corta", "Otra", "La respuesta larga y detallada", "Breve"), 2)
        }
        val warnings = review(deck(*questions.toTypedArray())).warnings
        assertEquals(1, warnings.size)
        assertTrue(warnings[0].contains("más larga en 4 de 4"))
    }

    @Test
    fun flagsPositionalOptionsDuplicatesAndMissingIntros() {
        val json = deck(
            singleChoice("Igual", listOf("Uno", "Dos", "Todas las anteriores"), 0),
            singleChoice("igual?", listOf("Uno", "Dos", "A y B"), 1, unit = "U2")
        )
        val warnings = review(json).warnings
        assertTrue(warnings.any { it.contains("anteriores") && it.contains("#1, #2") })
        assertTrue(warnings.any { it.startsWith("Enunciados repetidos en #2") })
        assertTrue(warnings.any { it.contains("sin introducción") && it.contains("U2") })
    }

    @Test
    fun extractsJsonFromChatAnswerWithTextAround() {
        val answer = "Aquí tienes tu mazo:\n\n```json\n${JsonDeckImporter.SAMPLE_TEMPLATE_JSON}\n```\n¡Suerte!"
        assertTrue(looksLikeDeckJson(answer))
        assertEquals("Biología Celular", JsonDeckImporter.parseDeck(answer).getOrThrow().title)

        val bare = "Listo, este es el JSON: ${JsonDeckImporter.SAMPLE_TEMPLATE_JSON} Avísame si quieres más."
        assertEquals("Biología Celular", JsonDeckImporter.parseDeck(bare).getOrThrow().title)
    }

    @Test
    fun repairsJsonCopiedFromARenderedChatMessage() {
        val sample = JsonDeckImporter.SAMPLE_TEMPLATE_JSON
        // Non-breaking spaces as indentation, as chat apps copy them.
        val nbsp = sample.replace("  ", "  ").replace(": [", ": [")
        assertEquals("Biología Celular", JsonDeckImporter.parseDeck(nbsp).getOrThrow().title)
        // Every straight quote turned typographic.
        var opening = true
        val curly = sample.map { c ->
            if (c == '"') (if (opening) '“' else '”').also { opening = !opening } else c
        }.joinToString("")
        assertEquals(4, JsonDeckImporter.parseDeck(curly).getOrThrow().questions.size)
        // Trailing commas.
        val trailing = sample.replace("\"Lisosoma\"\n      ]", "\"Lisosoma\",\n      ]")
        assertEquals(4, JsonDeckImporter.parseDeck(trailing).getOrThrow().questions.size)
        // Real damage still reports the original error.
        assertTrue(JsonDeckImporter.parseDeck(sample.replace("\"questions\"", "questions: :")).isFailure)
    }

    @Test
    fun promptAsksForASingleCodeBlock() {
        assertTrue(DeckAuthoringGuide.buildPrompt("Redes", 40).contains("UN SOLO bloque de código"))
    }

    @Test
    fun copiedPromptIsNotMistakenForADeck() {
        assertFalse(looksLikeDeckJson(DeckAuthoringGuide.buildPrompt("Redes", 40)))
        assertFalse(looksLikeDeckJson("hola"))
    }

    @Test
    fun builtPromptFillsTopicCountAndMaterial() {
        val prompt = DeckAuthoringGuide.buildPrompt("  Subredes IPv4 ", 60, "Máscara /24 = 256 direcciones")
        assertTrue(prompt.contains("TEMA: Subredes IPv4\n"))
        assertTrue(prompt.contains("CANTIDAD DE PREGUNTAS: 60"))
        assertTrue(prompt.contains("Máscara /24 = 256 direcciones"))
        assertFalse(prompt.contains("[escribe aquí el tema]"))

        val noMaterial = DeckAuthoringGuide.buildPrompt("Redes", 20)
        assertFalse(noMaterial.contains("MATERIAL DE APOYO"))
        assertTrue(DeckAuthoringGuide.AI_PROMPT.endsWith("[pega aquí apuntes o un texto base]"))
    }

    @Test
    fun fixPromptListsEveryProblem() {
        val fix = DeckAuthoringGuide.buildFixPrompt(listOf("Problema A", "Problema B"))
        assertTrue(fix.contains("- Problema A\n- Problema B"))
        assertTrue(fix.contains("solo con el JSON completo"))
    }
}
