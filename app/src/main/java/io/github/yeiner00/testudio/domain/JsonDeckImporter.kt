package io.github.yeiner00.testudio.domain

import io.github.yeiner00.testudio.data.model.MatchingPair
import io.github.yeiner00.testudio.data.model.QuestionPayload
import io.github.yeiner00.testudio.data.model.QuestionType
import io.github.yeiner00.testudio.data.model.StudyQuestion
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonEncodingException
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.text.Normalizer

data class ParsedQuestion(
    val type: QuestionType,
    val prompt: String,
    val payloadJson: String,
    val explanation: String,
    val unit: String = "",
    val level: Int = MIN_LEVEL
)

const val MIN_LEVEL = 1
const val MAX_LEVEL = 3

/**
 * A course unit's introduction: the key ideas shown before its first question. One idea per
 * line. Units are still ordered by their first question in the deck.
 */
data class DeckUnit(
    val name: String,
    val intro: String
)

data class ParsedDeck(
    val title: String,
    val description: String,
    val questions: List<ParsedQuestion>,
    val group: String = "",
    val units: List<DeckUnit> = emptyList()
)

object JsonDeckImporter {

    /**
     * Placeholder older versions stored when a question had no explanation. It is not an
     * explanation, so it is treated as empty wherever it is read back.
     */
    const val LEGACY_MISSING_EXPLANATION = "No se incluyó explicación adicional en este JSON."

    /** Drops the legacy placeholder: a question without explanation has an empty one. */
    fun cleanExplanation(raw: String): String =
        if (raw.trim() == LEGACY_MISSING_EXPLANATION) "" else raw

    const val MAX_BYTES = 2 * 1024 * 1024
    private const val SIZE_ERROR = "El mazo supera los 2 MiB. Divídelo en archivos más pequeños."

    fun readFile(input: InputStream): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            require(output.size() + count <= MAX_BYTES) { SIZE_ERROR }
            output.write(buffer, 0, count)
        }
        return output.toString("UTF-8").removePrefix("\uFEFF")
    }

    private val moshi: Moshi = Moshi.Builder().build()

    private val mapType = Types.newParameterizedType(
        Map::class.java,
        String::class.java,
        Any::class.java
    )
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(mapType)
    private val prettyMapAdapter = mapAdapter.indent("  ")
    private val listAdapter = moshi.adapter<List<Any?>>(
        Types.newParameterizedType(List::class.java, Any::class.java)
    )

    fun parseDeck(rawJson: String): Result<ParsedDeck> = runCatching {
        require(rawJson.length <= MAX_BYTES && rawJson.toByteArray().size <= MAX_BYTES) { SIZE_ERROR }
        val trimmed = stripMarkdownFence(rawJson.trim())
        require(trimmed.isNotEmpty()) { "El archivo JSON está vacío." }

        val root = try {
            readRoot(trimmed, lenient = false)
        } catch (e: IllegalArgumentException) {
            // Text copied from a chat's rendered answer (not its code block) often carries
            // invisible spaces, typographic quotes or trailing commas. Retry once with those
            // repaired; if that still fails, report the original error.
            val repaired = repairCopiedJson(trimmed)
            runCatching { readRoot(repaired, lenient = true) }.getOrNull()
                ?: throw IllegalArgumentException("${e.message} Revisa la plantilla de ejemplo.", e)
        }

        val title = firstNonBlankString(root, "title", "titulo", "name")
            ?: throw IllegalArgumentException("Falta el campo obligatorio \"title\" del mazo.")
        val description = firstNonBlankString(root, "description", "descripcion") ?: ""
        val group = firstNonBlankString(root, "group", "grupo", "category", "categoria") ?: ""

        val rawQuestions = (root["questions"] ?: root["preguntas"]) as? List<*>
            ?: throw IllegalArgumentException("Falta el arreglo \"questions\" con las preguntas.")

        require(rawQuestions.size <= 2000) { "El mazo supera las 2.000 preguntas. Divídelo en mazos más pequeños." }
        require(rawQuestions.isNotEmpty()) {
            "El arreglo \"questions\" debe contener al menos una pregunta."
        }

        val parsedQuestions = rawQuestions.mapIndexed { index, item ->
            val number = index + 1
            @Suppress("UNCHECKED_CAST")
            val qMap = item as? Map<String, Any?>
                ?: throw IllegalArgumentException("La pregunta #$number no es un objeto JSON válido.")
            try {
                parseQuestion(qMap, number)
            } catch (e: IllegalArgumentException) {
                // Quote the start of the prompt so the faulty question is easy to find in the file.
                val promptPreview = firstNonBlankString(qMap, "prompt", "question", "pregunta")
                    ?.let { if (it.length > 70) it.take(70) + "…" else it }
                if (promptPreview == null) throw e
                throw IllegalArgumentException("${e.message} (enunciado: \"$promptPreview\")", e)
            }
        }

        ParsedDeck(
            title = title,
            description = description,
            questions = parsedQuestions,
            group = group,
            units = parseUnits(root["units"] ?: root["unidades"])
        )
    }

    private fun readRoot(text: String, lenient: Boolean): Map<String, Any?> = try {
        (if (lenient) mapAdapter.lenient() else mapAdapter).fromJson(text)
    } catch (e: JsonEncodingException) {
        throw IllegalArgumentException(describeSyntaxError(e), e)
    } catch (e: JsonDataException) {
        throw IllegalArgumentException(
            "La raíz del JSON debe ser un objeto { \"title\": ..., \"questions\": [...] }. Detalle: ${e.message}",
            e
        )
    } catch (e: java.io.EOFException) {
        throw IllegalArgumentException(
            "El JSON termina antes de tiempo: faltan llaves } o corchetes ] de cierre.",
            e
        )
    } ?: throw IllegalArgumentException("No se pudo leer la estructura raíz del JSON.")

    /**
     * Undoes what copying a rendered chat message does to JSON: non-breaking and zero-width
     * spaces become plain spaces, typographic double quotes become " when the text has more
     * of them than straight ones (the app converted them all), and trailing commas before ]
     * or } are dropped. Only used as a second attempt, after the text failed as-is.
     */
    internal fun repairCopiedJson(text: String): String {
        var result = text
            .replace('\u00A0', ' ')
            .replace('\u202F', ' ')
            .replace('\u2007', ' ')
            .replace("\u200B", "")
            .replace("\u200C", "")
            .replace("\u200D", "")
            .replace("\uFEFF", "")
        val curly = result.count { it == '“' || it == '”' || it == '„' }
        val straight = result.count { it == '"' }
        if (curly > straight) {
            result = result.replace('“', '"').replace('”', '"').replace('„', '"')
        }
        return result.replace(Regex(""",(\s*[\]}])"""), "$1")
    }

    /**
     * Reads the optional top-level "units" list: { "name": ..., "intro": ... } per unit. The
     * intro may be a string (one idea per line) or a list of strings. Units without an intro
     * are skipped; a repeated name keeps its first intro.
     */
    private fun parseUnits(raw: Any?): List<DeckUnit> {
        if (raw == null) return emptyList()
        val list = raw as? List<*>
            ?: throw IllegalArgumentException("\"units\" debe ser un arreglo de objetos { \"name\", \"intro\" }.")
        val seen = mutableSetOf<String>()
        return list.mapIndexedNotNull { index, entry ->
            @Suppress("UNCHECKED_CAST")
            val uMap = entry as? Map<String, Any?>
                ?: throw IllegalArgumentException("La unidad #${index + 1} de \"units\" no es un objeto JSON válido.")
            val name = firstNonBlankString(uMap, "name", "nombre", "unit", "unidad", "title", "titulo")
                ?: throw IllegalArgumentException("La unidad #${index + 1} de \"units\" no tiene \"name\".")
            val rawIntro = uMap["intro"] ?: uMap["introduccion"] ?: uMap["introducción"] ?: uMap["resumen"]
            val intro = when (rawIntro) {
                is String -> rawIntro.trim()
                is List<*> -> rawIntro.mapNotNull { it?.toString()?.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
                null -> ""
                else -> throw IllegalArgumentException("La unidad \"$name\": \"intro\" debe ser texto o una lista de textos.")
            }
            val key = name.trim()
            if (intro.isEmpty() || !seen.add(key)) null else DeckUnit(key, intro)
        }
    }

    /** Stores unit intros in the deck row as a JSON array; blank when there are none. */
    fun serializeUnits(units: List<DeckUnit>): String =
        if (units.isEmpty()) "" else listAdapter.toJson(units.map { mapOf("name" to it.name, "intro" to it.intro) })

    fun deserializeUnits(json: String): List<DeckUnit> {
        if (json.isBlank()) return emptyList()
        val list = runCatching { listAdapter.fromJson(json) }.getOrNull() ?: return emptyList()
        return list.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            val name = map["name"]?.toString()?.trim().orEmpty()
            val intro = map["intro"]?.toString()?.trim().orEmpty()
            if (name.isEmpty() || intro.isEmpty()) null else DeckUnit(name, intro)
        }
    }

    fun serializePayload(payload: QuestionPayload): String {
        val map: Map<String, Any> = when (payload) {
            is QuestionPayload.SingleChoice -> mapOf(
                "options" to payload.options,
                "correctIndex" to payload.correctIndex
            )

            is QuestionPayload.MultipleChoice -> mapOf(
                "options" to payload.options,
                "correctIndices" to payload.correctIndices
            )

            is QuestionPayload.TrueFalse -> mapOf(
                "correctAnswer" to payload.correctAnswer
            )

            is QuestionPayload.Matching -> mapOf(
                "pairs" to payload.pairs.map { mapOf("left" to it.left, "right" to it.right) }
            )
        }
        return mapAdapter.toJson(map)
    }

    fun exportDeckToJson(
        title: String,
        description: String,
        questions: List<StudyQuestion>,
        group: String = "",
        units: List<DeckUnit> = emptyList()
    ): String {
        val exportedQuestions = questions.map { question ->
            linkedMapOf<String, Any>(
                "type" to question.type.storageKey
            ).apply {
                if (question.unit.isNotBlank()) put("unit", question.unit)
                if (question.unit.isNotBlank() || question.level != MIN_LEVEL) put("level", question.level)
                put("prompt", question.prompt)
                when (val payload = question.payload) {
                    is QuestionPayload.SingleChoice -> {
                        put("options", payload.options)
                        put("correctIndex", payload.correctIndex)
                    }
                    is QuestionPayload.MultipleChoice -> {
                        put("options", payload.options)
                        put("correctIndices", payload.correctIndices)
                    }
                    is QuestionPayload.TrueFalse -> {
                        put("correctAnswer", payload.correctAnswer)
                    }
                    is QuestionPayload.Matching -> {
                        put(
                            "pairs",
                            payload.pairs.map { pair ->
                                linkedMapOf("left" to pair.left, "right" to pair.right)
                            }
                        )
                    }
                }
                if (question.explanation.isNotBlank()) {
                    put("explanation", question.explanation)
                }
            }
        }

        val root = linkedMapOf<String, Any>(
            "title" to title
        ).apply {
            if (description.isNotBlank()) {
                put("description", description)
            }
            if (group.isNotBlank()) {
                put("group", group)
            }
            if (units.isNotEmpty()) {
                put(
                    "units",
                    units.map { unit ->
                        linkedMapOf<String, Any>(
                            "name" to unit.name,
                            "intro" to unit.intro.lines().map { it.trim() }.filter { it.isNotEmpty() }
                        )
                    }
                )
            }
            put("questions", exportedQuestions)
        }
        return prettyMapAdapter.toJson(root)
    }

    fun buildSuggestedFileName(title: String): String {
        val normalized = Normalizer.normalize(title, Normalizer.Form.NFD)
            .replace("\\p{Mn}+".toRegex(), "")
            .lowercase()
            .replace("[^a-z0-9]+".toRegex(), "_")
            .trim('_')
        val base = normalized.ifBlank { "mazo" }.take(48)
        return "$base.json"
    }

    fun deserializePayload(type: QuestionType, payloadJson: String): QuestionPayload {
        val map = mapAdapter.fromJson(payloadJson) ?: emptyMap()
        return when (type) {
            QuestionType.SINGLE_CHOICE -> {
                val options = readStringList(map["options"])
                val correctIndex = asInt(map["correctIndex"]) ?: 0
                QuestionPayload.SingleChoice(options, correctIndex)
            }

            QuestionType.MULTIPLE_CHOICE -> {
                val options = readStringList(map["options"])
                val correctIndices = (map["correctIndices"] as? List<*>)
                    ?.mapNotNull { asInt(it) }
                    ?: emptyList()
                QuestionPayload.MultipleChoice(options, correctIndices)
            }

            QuestionType.TRUE_FALSE -> {
                val correctAnswer = map["correctAnswer"] as? Boolean ?: true
                QuestionPayload.TrueFalse(correctAnswer)
            }

            QuestionType.MATCHING -> {
                val rawPairs = (map["pairs"] as? List<*>) ?: emptyList<Any?>()
                val pairs = rawPairs.mapNotNull { entry ->
                    @Suppress("UNCHECKED_CAST")
                    val pairMap = entry as? Map<String, Any?> ?: return@mapNotNull null
                    val left = pairMap["left"]?.toString().orEmpty()
                    val right = pairMap["right"]?.toString().orEmpty()
                    if (left.isNotBlank() && right.isNotBlank()) MatchingPair(left, right) else null
                }
                QuestionPayload.Matching(pairs)
            }
        }
    }

    private fun parseQuestion(qMap: Map<String, Any?>, number: Int): ParsedQuestion {
        val rawType = firstNonBlankString(qMap, "type", "tipo")?.lowercase()
            ?: throw IllegalArgumentException("Pregunta #$number: falta el campo \"type\".")

        val type = when (rawType) {
            "single_choice", "single", "opcion_unica", "seleccion_unica" -> QuestionType.SINGLE_CHOICE
            "multiple_choice", "multiple", "respuesta_multiple", "opcion_multiple", "seleccion_multiple" ->
                QuestionType.MULTIPLE_CHOICE

            "true_false", "boolean", "verdadero_falso", "vf" -> QuestionType.TRUE_FALSE
            "matching", "match", "asocie", "emparejamiento" -> QuestionType.MATCHING
            else -> throw IllegalArgumentException(
                "Pregunta #$number: tipo desconocido \"$rawType\". Usa single_choice, multiple_choice, true_false o matching."
            )
        }

        val prompt = firstNonBlankString(qMap, "prompt", "question", "pregunta")
            ?: throw IllegalArgumentException("Pregunta #$number: falta el enunciado \"prompt\".")

        val explanation = cleanExplanation(
            firstNonBlankString(qMap, "explanation", "razon", "explicacion").orEmpty()
        )

        val payload: QuestionPayload = when (type) {
            QuestionType.SINGLE_CHOICE -> {
                val options = readStringList(qMap["options"] ?: qMap["opciones"])
                require(options.size >= 2) {
                    "Pregunta #$number: \"options\" necesita al menos 2 opciones."
                }
                val correctIdx = asInt(qMap["correctIndex"] ?: qMap["correct_index"] ?: qMap["correcta"])
                    ?: throw IllegalArgumentException("Pregunta #$number: falta \"correctIndex\".")
                require(correctIdx in options.indices) {
                    "Pregunta #$number: \"correctIndex\" ($correctIdx) está fuera del rango de opciones."
                }
                QuestionPayload.SingleChoice(options, correctIdx)
            }

            QuestionType.MULTIPLE_CHOICE -> {
                val options = readStringList(qMap["options"] ?: qMap["opciones"])
                require(options.size >= 2) {
                    "Pregunta #$number: \"options\" necesita al menos 2 opciones."
                }
                val rawIndices = (qMap["correctIndices"] ?: qMap["correct_indices"] ?: qMap["correctas"]) as? List<*>
                    ?: throw IllegalArgumentException("Pregunta #$number: falta el arreglo \"correctIndices\".")
                val indices = rawIndices.map {
                    requireNotNull(asInt(it)) { "Pregunta #$number: cada índice de respuesta debe ser un entero." }
                }.distinct()
                require(indices.isNotEmpty() && indices.all { it in options.indices }) {
                    "Pregunta #$number: \"correctIndices\" debe contener índices válidos dentro de \"options\"."
                }
                QuestionPayload.MultipleChoice(options, indices)
            }

            QuestionType.TRUE_FALSE -> {
                val rawAnswer = qMap["correctAnswer"] ?: qMap["correct_answer"] ?: qMap["respuesta"]
                val boolVal = when (rawAnswer) {
                    is Boolean -> rawAnswer
                    is String -> when (rawAnswer.trim().lowercase()) {
                        "true", "verdadero", "v", "si", "sí" -> true
                        "false", "falso", "f", "no" -> false
                        else -> null
                    }
                    else -> null
                } ?: throw IllegalArgumentException(
                    "Pregunta #$number: falta un valor booleano válido en \"correctAnswer\" (true o false)."
                )
                QuestionPayload.TrueFalse(boolVal)
            }

            QuestionType.MATCHING -> {
                val rawPairs = (qMap["pairs"] ?: qMap["pares"]) as? List<*>
                    ?: throw IllegalArgumentException("Pregunta #$number: falta el arreglo \"pairs\".")
                val pairs = rawPairs.mapIndexed { pIdx, entry ->
                    @Suppress("UNCHECKED_CAST")
                    val pMap = entry as? Map<String, Any?>
                        ?: throw IllegalArgumentException("Pregunta #$number: el par #${pIdx + 1} no es un objeto válido.")
                    val left = firstNonBlankString(pMap, "left", "izquierda", "concepto")
                        ?: throw IllegalArgumentException("Pregunta #$number: falta \"left\" en el par #${pIdx + 1}.")
                    val right = firstNonBlankString(pMap, "right", "derecha", "definicion")
                        ?: throw IllegalArgumentException("Pregunta #$number: falta \"right\" en el par #${pIdx + 1}.")
                    MatchingPair(left, right)
                }
                require(pairs.size >= 2) {
                    "Pregunta #$number: el tipo \"matching\" necesita al menos 2 pares."
                }
                QuestionPayload.Matching(pairs)
            }
        }

        return ParsedQuestion(
            type = type,
            prompt = prompt,
            payloadJson = serializePayload(payload),
            explanation = explanation,
            unit = firstNonBlankString(qMap, "unit", "unidad", "modulo", "módulo", "module").orEmpty(),
            level = parseLevel(qMap["level"] ?: qMap["nivel"], number)
        )
    }

    /**
     * Reads the question level: a number 1–3 or its name (concepto, relación, aplicación).
     * Missing means level 1, so decks written before levels existed still import.
     */
    private fun parseLevel(raw: Any?, number: Int): Int {
        if (raw == null) return MIN_LEVEL
        if (raw is String && raw.isBlank()) return MIN_LEVEL
        val byName = (raw as? String)?.let { text ->
            when (Normalizer.normalize(text.trim().lowercase(), Normalizer.Form.NFD).replace("\\p{Mn}+".toRegex(), "")) {
                "concepto", "basico", "base" -> 1
                "relacion", "intermedio" -> 2
                "aplicacion", "avanzado", "caso" -> 3
                else -> null
            }
        }
        // JSON numbers arrive as Double: 2.0 is level 2, while 2.5 is not a level.
        val wholeNumber = (raw as? Double)?.takeIf { it % 1.0 == 0.0 }?.toLong()
        val level = byName ?: if (raw is Double) wholeNumber?.toInt() else asInt(raw)
        require(level != null && level in MIN_LEVEL..MAX_LEVEL) {
            "Pregunta #$number: \"level\" debe ser 1 (concepto), 2 (relación) o 3 (aplicación); se recibió \"${wholeNumber ?: raw}\"."
        }
        return level
    }

    /**
     * Turns Moshi's syntax error ("Unterminated string at path $.questions[3].prompt") into a
     * Spanish message that says which question is broken and what is likely wrong.
     */
    private fun describeSyntaxError(e: JsonEncodingException): String {
        val raw = e.message.orEmpty()
        val path = raw.substringAfter(" at path ", missingDelimiterValue = "").trim()
        val reason = raw.substringBefore(" at path ").trim()
        val hint = when {
            reason.startsWith("Unterminated string") -> "hay un texto sin comilla de cierre \""
            reason.startsWith("Unterminated object") -> "falta una coma , entre campos o una llave } de cierre"
            reason.startsWith("Unterminated array") -> "falta una coma , entre elementos o un corchete ] de cierre"
            reason.startsWith("Expected name") -> "se esperaba el nombre de un campo entre comillas (¿coma , sobrante?)"
            reason.startsWith("Expected value") -> "falta un valor (¿coma , sobrante o valor vacío?)"
            reason.contains("escape sequence") -> "hay una barra invertida \\ no válida dentro de un texto"
            reason.contains("malformed JSON") -> "el texto no es JSON válido (¿comillas simples, comentarios o texto suelto?)"
            else -> reason
        }
        val questionNumber = Regex("""^\$\.(?:questions|preguntas)\[(\d+)]""")
            .find(path)?.groupValues?.get(1)?.toIntOrNull()?.plus(1)
        val location = when {
            questionNumber != null -> "en la pregunta #$questionNumber"
            path.isNotBlank() && path != "$" -> "cerca de $path"
            else -> "en la raíz del JSON"
        }
        return buildString {
            append("JSON mal formado $location: $hint.")
            if (path.isNotBlank()) append(" Ruta: $path.")
            append(" Detalle técnico: $raw")
        }
    }

    /**
     * AI chats often wrap the JSON in a ```json … ``` Markdown block, sometimes with a line of
     * text before or after it ("Aquí tienes tu mazo:"). Returns just the JSON part; text that
     * already starts with { is returned as-is.
     */
    internal fun stripMarkdownFence(text: String): String {
        if (text.startsWith("{")) return text
        val fenceStart = text.indexOf("```")
        if (fenceStart >= 0) {
            val afterOpening = text.indexOf('\n', fenceStart)
            if (afterOpening >= 0) {
                val fenceEnd = text.indexOf("```", afterOpening)
                val body = if (fenceEnd >= 0) text.substring(afterOpening + 1, fenceEnd) else text.substring(afterOpening + 1)
                return body.trim()
            }
        }
        // Loose text around a bare object: keep from the first { to the last }.
        val open = text.indexOf('{')
        val close = text.lastIndexOf('}')
        return if (open > 0 && close > open) text.substring(open, close + 1) else text
    }

    private fun firstNonBlankString(map: Map<String, Any?>, vararg keys: String): String? {
        for (key in keys) {
            val value = map[key]?.toString()?.trim()
            if (!value.isNullOrBlank()) return value
        }
        return null
    }

    private fun readStringList(raw: Any?): List<String> {
        val list = raw as? List<*> ?: return emptyList()
        return list.map {
            require(it is String && it.isNotBlank()) { "Cada opción debe contener texto." }
            it.trim()
        }
    }

    private fun asInt(raw: Any?): Int? = when (raw) {
        is Int -> raw
        is Number -> raw.toInt().takeIf { it.toDouble() == raw.toDouble() }
        is String -> raw.toIntOrNull()
        else -> null
    }

    val SAMPLE_TEMPLATE_JSON = """
{
  "title": "Biología Celular",
  "description": "Mini curso de ejemplo: organelos y material genético de la célula",
  "units": [
    {
      "name": "Organelos",
      "intro": [
        "Cada organelo cumple una tarea: la mitocondria produce energía (ATP) y el ribosoma fabrica proteínas.",
        "El lisosoma digiere restos y el aparato de Golgi empaqueta y distribuye proteínas."
      ]
    },
    {
      "name": "Material genético",
      "intro": "El ADN guarda las instrucciones de la célula. Mitocondrias y cloroplastos tienen ADN propio."
    }
  ],
  "questions": [
    {
      "type": "single_choice",
      "unit": "Organelos",
      "level": 1,
      "prompt": "¿Qué organelo produce la mayor parte del ATP celular?",
      "options": [
        "Ribosoma",
        "Mitocondria",
        "Aparato de Golgi",
        "Lisosoma"
      ],
      "correctIndex": 1,
      "explanation": "La mitocondria obtiene energía de los nutrientes mediante la respiración celular. El aparato de Golgi no produce energía: empaqueta y distribuye proteínas."
    },
    {
      "type": "true_false",
      "unit": "Organelos",
      "level": 2,
      "prompt": "Ribosomas y lisosomas cumplen la misma función: fabricar proteínas.",
      "correctAnswer": false,
      "explanation": "Son funciones opuestas: el ribosoma fabrica proteínas y el lisosoma digiere moléculas y restos celulares."
    },
    {
      "type": "single_choice",
      "unit": "Organelos",
      "level": 3,
      "prompt": "Una célula muscular gasta mucha energía. ¿Qué organelo esperarías encontrar en mayor cantidad?",
      "options": [
        "Lisosomas",
        "Vacuolas",
        "Mitocondrias",
        "Ribosomas"
      ],
      "correctIndex": 2,
      "explanation": "Más gasto de energía exige más ATP, y el ATP sale de las mitocondrias. Los ribosomas abundan en células que fabrican muchas proteínas, no en las que gastan energía."
    },
    {
      "type": "multiple_choice",
      "unit": "Material genético",
      "level": 2,
      "prompt": "¿Qué organelos tienen su propio ADN?",
      "options": [
        "Mitocondria",
        "Ribosoma",
        "Cloroplasto",
        "Lisosoma"
      ],
      "correctIndices": [0, 2],
      "explanation": "Mitocondrias y cloroplastos conservan ADN propio porque descienden de bacterias antiguas. El ribosoma lee instrucciones genéticas, pero no guarda ADN propio."
    }
  ]
}
    """.trimIndent()

    val SECOND_PRELOADED_DECK_JSON = """
{
  "title": "Fundamentos de Programación",
  "description": "Mini curso de ejemplo: estructuras de datos y orientación a objetos",
  "questions": [
    {
      "type": "single_choice",
      "unit": "Estructuras de datos",
      "level": 1,
      "prompt": "¿Qué estructura atiende primero al elemento que llegó primero (FIFO)?",
      "options": [
        "Cola",
        "Pila",
        "Árbol binario",
        "Conjunto"
      ],
      "correctIndex": 0,
      "explanation": "La cola funciona como una fila: entra por un extremo y sale por el otro. La pila hace lo contrario: sale primero lo último que entró."
    },
    {
      "type": "true_false",
      "unit": "Estructuras de datos",
      "level": 1,
      "prompt": "Una pila (stack) sigue el principio FIFO: primero en entrar, primero en salir.",
      "correctAnswer": false,
      "explanation": "La pila sigue LIFO: el último elemento en entrar es el primero en salir, como una pila de platos. FIFO es el principio de la cola."
    },
    {
      "type": "single_choice",
      "unit": "Estructuras de datos",
      "level": 3,
      "prompt": "Un editor de texto debe deshacer la última acción realizada. ¿Qué estructura usarías?",
      "options": [
        "Cola",
        "Pila",
        "Conjunto",
        "Tabla hash"
      ],
      "correctIndex": 1,
      "explanation": "Deshacer siempre revierte lo más reciente primero, que es exactamente LIFO. Una cola desharía primero la acción más antigua."
    },
    {
      "type": "multiple_choice",
      "unit": "Programación orientada a objetos",
      "level": 1,
      "prompt": "¿Cuáles son pilares de la programación orientada a objetos?",
      "options": [
        "Encapsulamiento",
        "Polimorfismo",
        "Recursividad",
        "Herencia"
      ],
      "correctIndices": [0, 1, 3],
      "explanation": "Encapsulamiento, herencia y polimorfismo (junto con la abstracción) son los pilares de la POO. La recursividad es una técnica que existe en cualquier paradigma."
    }
  ]
}
    """.trimIndent()
}
