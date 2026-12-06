package com.example.domain

import com.example.data.model.MatchingPair
import com.example.data.model.QuestionPayload
import com.example.data.model.QuestionType
import com.example.data.model.StudyQuestion
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonEncodingException
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.text.Normalizer

data class ParsedQuestion(
    val type: QuestionType,
    val prompt: String,
    val payloadJson: String,
    val explanation: String
)

data class ParsedDeck(
    val title: String,
    val description: String,
    val questions: List<ParsedQuestion>,
    val group: String = ""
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

    private val moshi: Moshi = Moshi.Builder().build()

    private val mapType = Types.newParameterizedType(
        Map::class.java,
        String::class.java,
        Any::class.java
    )
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(mapType)
    private val prettyMapAdapter = mapAdapter.indent("  ")

    fun parseDeck(rawJson: String): Result<ParsedDeck> = runCatching {
        val trimmed = stripMarkdownFence(rawJson.trim())
        require(trimmed.isNotEmpty()) { "El archivo JSON está vacío." }

        val root = try {
            mapAdapter.fromJson(trimmed)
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

        val title = firstNonBlankString(root, "title", "titulo", "name")
            ?: throw IllegalArgumentException("Falta el campo obligatorio \"title\" del mazo.")
        val description = firstNonBlankString(root, "description", "descripcion") ?: ""
        val group = firstNonBlankString(root, "group", "grupo", "category", "categoria") ?: ""

        val rawQuestions = (root["questions"] ?: root["preguntas"]) as? List<*>
            ?: throw IllegalArgumentException("Falta el arreglo \"questions\" con las preguntas.")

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
            group = group
        )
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
        group: String = ""
    ): String {
        val exportedQuestions = questions.map { question ->
            linkedMapOf<String, Any>(
                "type" to question.type.storageKey,
                "prompt" to question.prompt
            ).apply {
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
                val indices = rawIndices.mapNotNull { asInt(it) }.distinct()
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
            explanation = explanation
        )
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

    /** AI chats often wrap the JSON in a ```json … ``` Markdown block; accept it as-is. */
    internal fun stripMarkdownFence(text: String): String {
        if (!text.startsWith("```")) return text
        val withoutOpening = text.substringAfter('\n', missingDelimiterValue = "")
        return withoutOpening.trimEnd().removeSuffix("```").trim()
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
        return list.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }
    }

    private fun asInt(raw: Any?): Int? = when (raw) {
        is Int -> raw
        is Long -> raw.toInt()
        is Double -> raw.toInt()
        is Float -> raw.toInt()
        is String -> raw.toIntOrNull()
        else -> null
    }

    val SAMPLE_TEMPLATE_JSON = """
{
  "title": "Biología Celular",
  "description": "Conceptos esenciales de la célula eucariota y procariota",
  "questions": [
    {
      "type": "single_choice",
      "prompt": "¿Qué organelo produce la mayor parte del ATP celular?",
      "options": [
        "Ribosoma",
        "Mitocondria",
        "Aparato de Golgi",
        "Lisosoma"
      ],
      "correctIndex": 1,
      "explanation": "La mitocondria realiza la respiración aerobia y la fosforilación oxidativa para sintetizar ATP."
    },
    {
      "type": "true_false",
      "prompt": "Las células procariotas poseen un núcleo rodeado por membrana nuclear.",
      "correctAnswer": false,
      "explanation": "Las procariotas carecen de membrana nuclear; su ADN circular se ubica en el nucleoide."
    },
    {
      "type": "multiple_choice",
      "prompt": "¿Cuáles de las siguientes bases nitrogenadas están presentes en el ARN?",
      "options": [
        "Adenina",
        "Timina",
        "Uracilo",
        "Citosina"
      ],
      "correctIndices": [0, 2, 3],
      "explanation": "El ARN contiene Adenina, Uracilo, Citosina y Guanina; la Timina es exclusiva del ADN."
    },
    {
      "type": "matching",
      "prompt": "Asocia cada estructura celular con su función principal:",
      "pairs": [
        { "left": "Ribosoma", "right": "Síntesis de proteínas" },
        { "left": "Lisosoma", "right": "Digestión intracelular" },
        { "left": "Cloroplasto", "right": "Fotosíntesis" }
      ],
      "explanation": "Cada organelo mantiene compartimentos especializados para las funciones vitales de la célula."
    }
  ]
}
    """.trimIndent()

    val SECOND_PRELOADED_DECK_JSON = """
{
  "title": "Fundamentos de Programación",
  "description": "Estructuras de datos, complejidad y lógica básica",
  "questions": [
    {
      "type": "single_choice",
      "prompt": "¿Cuál es la complejidad temporal promedio de buscar una clave en una tabla hash bien distribuida?",
      "options": [
        "O(n)",
        "O(log n)",
        "O(1)",
        "O(n log n)"
      ],
      "correctIndex": 2,
      "explanation": "Una tabla hash accede directamente al índice calculado por la función hash, logrando búsqueda promedio en tiempo constante O(1)."
    },
    {
      "type": "true_false",
      "prompt": "Una pila (Stack) sigue el principio FIFO (First In, First Out).",
      "correctAnswer": false,
      "explanation": "Una pila sigue el principio LIFO (Last In, First Out): el último elemento en entrar es el primero en salir."
    },
    {
      "type": "multiple_choice",
      "prompt": "¿Cuáles de los siguientes son principios o características de la programación orientada a objetos?",
      "options": [
        "Encapsulamiento",
        "Polimorfismo",
        "Punteros desreferenciados",
        "Herencia"
      ],
      "correctIndices": [0, 1, 3],
      "explanation": "Encapsulamiento, polimorfismo y herencia (junto con abstracción) son pilares de la POO."
    },
    {
      "type": "matching",
      "prompt": "Asocia cada estructura de datos con su comportamiento característico:",
      "pairs": [
        { "left": "Cola (Queue)", "right": "Primero en entrar, primero en salir (FIFO)" },
        { "left": "Árbol binario de búsqueda", "right": "Hijos menores a la izquierda y mayores a la derecha" },
        { "left": "Conjunto (Set)", "right": "Colección sin elementos duplicados" }
      ],
      "explanation": "Elegir la estructura adecuada optimiza las operaciones de inserción, búsqueda y eliminación."
    }
  ]
}
    """.trimIndent()
}
