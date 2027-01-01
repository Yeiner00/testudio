package io.github.yeiner00.testudio.domain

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

    fun matchesTitle(
        title: String,
        normalizedTokens: List<String>
    ): Boolean {
        if (normalizedTokens.isEmpty()) return true
        val normalizedTitle = normalize(title)
        if (normalizedTitle.isEmpty()) return false
        return normalizedTokens.all { token -> normalizedTitle.contains(token) }
    }
}
