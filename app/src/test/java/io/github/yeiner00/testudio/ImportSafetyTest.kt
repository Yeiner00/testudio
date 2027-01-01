package io.github.yeiner00.testudio

import io.github.yeiner00.testudio.domain.JsonDeckImporter
import org.junit.Assert.*
import org.junit.Test

class ImportSafetyTest {
    @Test fun malformedInputShowsGuidanceInsteadOfParserInternals() {
        for (raw in listOf("Xyz", "{", "[]", "null", """{"title":}""")) {
            val error = requireNotNull(JsonDeckImporter.parseDeck(raw).exceptionOrNull())
            assertTrue(error.message.orEmpty().contains("plantilla de ejemplo"))
        }
    }

    private fun single(index: String, options: String = """["A","B"]""") =
        """{"title":"Prueba","questions":[{"type":"single","prompt":"Q","options":$options,"correctIndex":$index}]}"""

    @Test fun indexMustBeAnIntegerAndOptionsCannotShift() {
        assertTrue(JsonDeckImporter.parseDeck(single("1")).isSuccess)
        assertTrue(JsonDeckImporter.parseDeck(single("0.5")).isFailure)
        assertTrue(JsonDeckImporter.parseDeck(single("1", """["A","","B"]""")).isFailure)
    }

    @Test fun multipleChoiceDoesNotSilentlyDiscardInvalidAnswers() {
        val raw = """{"title":"T","questions":[{"type":"multiple","prompt":"Q","options":["A","B"],"correctIndices":[1,"x"]}]}"""
        assertTrue(JsonDeckImporter.parseDeck(raw).isFailure)
    }

    @Test fun fileAndPasteHaveTheSameByteLimit() {
        val excess = "ñ".repeat(JsonDeckImporter.MAX_BYTES / 2 + 1)
        val failure = assertThrows(IllegalArgumentException::class.java) {
            JsonDeckImporter.readFile(excess.byteInputStream())
        }
        assertEquals(failure.message, JsonDeckImporter.parseDeck(excess).exceptionOrNull()?.message)
    }

    @Test fun utf8FileWithByteOrderMark() {
        val input = "\uFEFF" + single("1")
        assertEquals(single("1"), JsonDeckImporter.readFile(input.byteInputStream()))
    }
}
