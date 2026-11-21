package com.example.domain

import com.example.data.local.DeckQuestionSearchRow
import java.text.Normalizer
import java.util.Locale

object DeckSearchEngine {

    private val diacriticsRegex = "\\p{Mn}+".toRegex()
    private val whitespaceRegex = "\\s+".toRegex()

    fun normalize(input: String): String {
        if (input.isBlank()) return ""
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
        return diacriticsRegex.replace(decomposed, "")
            .lowercase(Locale.ROOT)
            .trim()
    }

    fun tokenize(query: String): List<String> {
        val normalized = normalize(query)
        if (normalized.isEmpty()) return emptyList()
        return normalized.split(whitespaceRegex).filter { it.isNotEmpty() }
    }

    fun matchesDeck(
        title: String,
        description: String,
        questions: List<DeckQuestionSearchRow>,
        normalizedTokens: List<String>
    ): Boolean {
        if (normalizedTokens.isEmpty()) return true

        val headerText = buildString {
            append(normalize(title))
            if (description.isNotBlank()) {
                append(' ')
                append(normalize(description))
            }
        }

        val remainingTokens = normalizedTokens.filterNot { token -> headerText.contains(token) }
        if (remainingTokens.isEmpty()) return true
        if (questions.isEmpty()) return false

        val matchedInQuestions = BooleanArray(remainingTokens.size)
        var unmatchedCount = remainingTokens.size

        for (question in questions) {
            val questionText = buildString {
                append(normalize(question.prompt))
                val payloadText = JsonDeckImporter.extractPayloadReadableText(question.payloadJson)
                if (payloadText.isNotEmpty()) {
                    append(' ')
                    append(normalize(payloadText))
                }
                if (question.explanation.isNotBlank()) {
                    append(' ')
                    append(normalize(question.explanation))
                }
            }
            for (i in remainingTokens.indices) {
                if (!matchedInQuestions[i] && questionText.contains(remainingTokens[i])) {
                    matchedInQuestions[i] = true
                    unmatchedCount--
                    if (unmatchedCount == 0) return true
                }
            }
        }
        return false
    }
}
