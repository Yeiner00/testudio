package io.github.yeiner00.testudio.domain

import io.github.yeiner00.testudio.data.model.QuestionPayload
import io.github.yeiner00.testudio.data.model.QuestionType
import java.text.Normalizer

/**
 * Summary of a parsed deck shown before it is imported: what it contains and which
 * questions break the authoring rules the AI prompt asks for. Warnings never block the
 * import; they are written so they can be pasted back to the AI as a correction request.
 */
data class DeckReview(
    val title: String,
    val description: String,
    val group: String,
    val questionCount: Int,
    /** Unit names in course order (first appearance in the deck). */
    val units: List<String>,
    val unitsWithIntro: Int,
    /** Questions per level, 1..3. */
    val levelCounts: Map<Int, Int>,
    val typeCounts: Map<QuestionType, Int>,
    val warnings: List<String>
)

object DeckReviewer {

    /** Below this many eligible questions a share is noise, not a pattern. */
    private const val MIN_SAMPLE = 4
    private const val MAX_LISTED = 5

    fun review(deck: ParsedDeck): DeckReview {
        val questions = deck.questions
        val units = questions.map { it.unit.trim() }.filter { it.isNotEmpty() }.distinct()
        val intros = deck.units.map { it.name.trim() }.toSet()

        val warnings = buildList {
            longestCorrectWarning(questions)?.let(::add)
            forbiddenOptionsWarning(questions)?.let(::add)
            duplicatePromptsWarning(questions)?.let(::add)
            trueFalseBalanceWarning(questions)?.let(::add)
            missingExplanationWarning(questions)?.let(::add)
            if (units.isNotEmpty()) {
                val withoutUnit = questions.indices.filter { questions[it].unit.isBlank() }
                if (withoutUnit.isNotEmpty()) {
                    add("${countText(withoutUnit.size)} sin \"unit\" (${numbers(withoutUnit)}): quedan fuera de la ruta del curso.")
                }
                val missingIntro = units.filter { it !in intros }
                if (missingIntro.isNotEmpty() && missingIntro.size < units.size) {
                    add("Unidades sin introducción en \"units\": ${missingIntro.joinToString(", ")}.")
                } else if (missingIntro.size == units.size) {
                    add("Ninguna unidad tiene introducción: agrega \"units\" con 2 o 3 ideas clave por unidad.")
                }
            } else if (questions.size >= 10) {
                add("Ninguna pregunta tiene \"unit\": el mazo no se enseña como curso por unidades.")
            }
        }

        return DeckReview(
            title = deck.title,
            description = deck.description,
            group = deck.group,
            questionCount = questions.size,
            units = units,
            unitsWithIntro = units.count { it in intros },
            levelCounts = (MIN_LEVEL..MAX_LEVEL).associateWith { level -> questions.count { it.level == level } },
            typeCounts = questions.groupingBy { it.type }.eachCount(),
            warnings = warnings
        )
    }

    /** The correct option being the longest one lets the answer be guessed without knowing it. */
    private fun longestCorrectWarning(questions: List<ParsedQuestion>): String? {
        var eligible = 0
        val flagged = mutableListOf<Int>()
        questions.forEachIndexed { index, question ->
            if (question.type != QuestionType.SINGLE_CHOICE) return@forEachIndexed
            val payload = payloadOf(question) as? QuestionPayload.SingleChoice ?: return@forEachIndexed
            if (payload.options.size < 3) return@forEachIndexed
            eligible++
            val correctLength = payload.options[payload.correctIndex].length
            val othersMax = payload.options.filterIndexed { i, _ -> i != payload.correctIndex }.maxOf { it.length }
            if (correctLength > othersMax) flagged += index
        }
        if (eligible < MIN_SAMPLE || flagged.size * 2 < eligible) return null
        return "La respuesta correcta es la opción más larga en ${flagged.size} de $eligible preguntas de opción única " +
            "(${numbers(flagged)}): se adivina por su largo. Iguala el largo de las opciones."
    }

    private val forbiddenPatterns = listOf(
        Regex("""\btodas las anteriores\b"""),
        Regex("""\bninguna de las anteriores\b"""),
        Regex("""\btodas las opciones\b"""),
        Regex("""^[a-e] y [a-e]$""")
    )

    private fun forbiddenOptionsWarning(questions: List<ParsedQuestion>): String? {
        val flagged = questions.indices.filter { index ->
            optionsOf(questions[index]).any { option ->
                val text = normalize(option)
                forbiddenPatterns.any { it.containsMatchIn(text) }
            }
        }
        if (flagged.isEmpty()) return null
        return "Opciones como \"todas/ninguna de las anteriores\" o \"A y B\" en ${numbers(flagged)}: " +
            "la app baraja las opciones, así que dejan de tener sentido."
    }

    private fun duplicatePromptsWarning(questions: List<ParsedQuestion>): String? {
        val seen = mutableMapOf<String, Int>()
        val duplicates = mutableListOf<Int>()
        questions.forEachIndexed { index, question ->
            val key = normalize(question.prompt)
            if (seen.putIfAbsent(key, index) != null) duplicates += index
        }
        if (duplicates.isEmpty()) return null
        return "Enunciados repetidos en ${numbers(duplicates)}."
    }

    private fun trueFalseBalanceWarning(questions: List<ParsedQuestion>): String? {
        val answers = questions.mapNotNull { (payloadOf(it) as? QuestionPayload.TrueFalse)?.correctAnswer }
        if (answers.size < 6) return null
        val trueCount = answers.count { it }
        val share = trueCount.toDouble() / answers.size
        if (share in 0.25..0.75) return null
        return "De ${answers.size} preguntas de verdadero/falso, $trueCount son verdaderas: " +
            "equilibra mitad y mitad para que no se adivinen."
    }

    private fun missingExplanationWarning(questions: List<ParsedQuestion>): String? {
        val missing = questions.indices.filter { questions[it].explanation.isBlank() }
        if (missing.isEmpty()) return null
        return "${countText(missing.size)} sin \"explanation\" (${numbers(missing)}): al responder no se enseña nada."
    }

    private fun payloadOf(question: ParsedQuestion): QuestionPayload? =
        runCatching { JsonDeckImporter.deserializePayload(question.type, question.payloadJson) }.getOrNull()

    private fun optionsOf(question: ParsedQuestion): List<String> = when (val payload = payloadOf(question)) {
        is QuestionPayload.SingleChoice -> payload.options
        is QuestionPayload.MultipleChoice -> payload.options
        else -> emptyList()
    }

    private fun countText(count: Int): String = if (count == 1) "1 pregunta" else "$count preguntas"

    /** "#2, #5, #9" or "#2, #5, #9, #11, #14 y 3 más" (1-based question numbers). */
    private fun numbers(indices: List<Int>): String {
        val listed = indices.take(MAX_LISTED).joinToString(", ") { "#${it + 1}" }
        val rest = indices.size - MAX_LISTED
        return if (rest > 0) "$listed y $rest más" else listed
    }

    private fun normalize(text: String): String =
        Normalizer.normalize(text.trim().lowercase(), Normalizer.Form.NFD)
            .replace("\\p{Mn}+".toRegex(), "")
            .replace("\\s+".toRegex(), " ")
            .trimEnd('.', '?', '!', ' ')
}

/**
 * Text that looks like a deck an AI wrote: a JSON object (optionally inside a ```json block)
 * with a questions list. Used to offer the clipboard contents without parsing every copy.
 */
fun looksLikeDeckJson(text: String): Boolean {
    val trimmed = text.trim()
    val body = JsonDeckImporter.stripMarkdownFence(trimmed)
    // The JSON must be most of the text: the AI prompt itself also contains a small example
    // object, and copying the prompt must not be mistaken for a deck.
    return body.startsWith("{") &&
        body.length * 2 >= trimmed.length &&
        (body.contains("\"questions\"") || body.contains("\"preguntas\""))
}
