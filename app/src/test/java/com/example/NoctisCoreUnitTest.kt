package com.example

import com.example.data.local.QuestionEntity
import com.example.data.model.MatchingPair
import com.example.data.model.QuestionPayload
import com.example.data.model.QuestionType
import com.example.data.model.StudyQuestion
import com.example.data.model.UserAnswer
import com.example.domain.DeckSearchEngine
import com.example.domain.JsonDeckImporter
import com.example.domain.QuizEvaluator
import com.example.domain.SpacedRepetitionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoctisCoreUnitTest {

    @Test
    fun bothPreloadedDecksParseAllFourQuestionTypes() {
        val deck1 = JsonDeckImporter.parseDeck(JsonDeckImporter.SAMPLE_TEMPLATE_JSON).getOrThrow()
        assertEquals("Biología Celular", deck1.title)
        assertEquals(4, deck1.questions.size)
        assertEquals(QuestionType.SINGLE_CHOICE, deck1.questions[0].type)
        assertEquals(QuestionType.TRUE_FALSE, deck1.questions[1].type)
        assertEquals(QuestionType.MULTIPLE_CHOICE, deck1.questions[2].type)
        assertEquals(QuestionType.MATCHING, deck1.questions[3].type)

        val deck2 = JsonDeckImporter.parseDeck(JsonDeckImporter.SECOND_PRELOADED_DECK_JSON).getOrThrow()
        assertEquals("Fundamentos de Programación", deck2.title)
        assertEquals(4, deck2.questions.size)
        assertEquals(QuestionType.SINGLE_CHOICE, deck2.questions[0].type)
        assertEquals(QuestionType.TRUE_FALSE, deck2.questions[1].type)
        assertEquals(QuestionType.MULTIPLE_CHOICE, deck2.questions[2].type)
        assertEquals(QuestionType.MATCHING, deck2.questions[3].type)
    }

    @Test
    fun invalidJsonReturnsDescriptiveError() {
        val badJson = """{"title": "Test", "questions": [{"type": "single_choice", "prompt": "Q?", "options": ["A", "B"], "correctIndex": 5}]}"""
        val result = JsonDeckImporter.parseDeck(badJson)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("fuera del rango") == true)
    }

    @Test
    fun evaluatorHandlesMultipleChoiceAndMatching() {
        val multiQuestion = StudyQuestion(
            id = 1L,
            deckId = 1L,
            type = QuestionType.MULTIPLE_CHOICE,
            prompt = "Select A & C",
            payload = QuestionPayload.MultipleChoice(listOf("A", "B", "C"), listOf(0, 2)),
            explanation = "A and C are correct.",
            nextReviewAt = 0L,
            intervalMinutes = 0L,
            easeFactor = 2.5f,
            repetitions = 0,
            lapses = 0,
            lastReviewedAt = null,
            lastResultCorrect = null
        )
        assertTrue(QuizEvaluator.evaluate(multiQuestion, UserAnswer.MultipleChoice(setOf(0, 2))).isCorrect)
        assertFalse(QuizEvaluator.evaluate(multiQuestion, UserAnswer.MultipleChoice(setOf(0, 1))).isCorrect)

        val matchQuestion = StudyQuestion(
            id = 2L,
            deckId = 1L,
            type = QuestionType.MATCHING,
            prompt = "Match pairs",
            payload = QuestionPayload.Matching(
                listOf(MatchingPair("L1", "R1"), MatchingPair("L2", "R2"))
            ),
            explanation = "1->1, 2->2.",
            nextReviewAt = 0L,
            intervalMinutes = 0L,
            easeFactor = 2.5f,
            repetitions = 0,
            lapses = 0,
            lastReviewedAt = null,
            lastResultCorrect = null
        )
        assertTrue(QuizEvaluator.evaluate(matchQuestion, UserAnswer.Matching(mapOf(0 to 0, 1 to 1))).isCorrect)
        assertFalse(QuizEvaluator.evaluate(matchQuestion, UserAnswer.Matching(mapOf(0 to 1, 1 to 0))).isCorrect)
    }

    @Test
    fun spacedRepetitionTracksAttemptsAndCooldowns() {
        val now = 1_700_000_000_000L
        val entity = QuestionEntity(
            id = 1L,
            deckId = 1L,
            type = "single_choice",
            prompt = "Q",
            payloadJson = "{}",
            explanation = "E",
            nextReviewAt = now
        )
        val afterFirstCorrect = SpacedRepetitionEngine.scheduleNext(entity, isCorrect = true, nowMillis = now)
        assertEquals(1, afterFirstCorrect.repetitions)
        assertEquals(1, afterFirstCorrect.totalAttempts)
        assertEquals(0, afterFirstCorrect.wrongCount)
        assertEquals(12L * 60L, afterFirstCorrect.intervalMinutes)

        val afterWrong = SpacedRepetitionEngine.scheduleNext(afterFirstCorrect, isCorrect = false, nowMillis = now + 500)
        assertEquals(0, afterWrong.repetitions)
        assertEquals(1, afterWrong.lapses)
        assertEquals(2, afterWrong.totalAttempts)
        assertEquals(1, afterWrong.wrongCount)
        assertEquals(now + 500, afterWrong.lastWrongAt)
        assertEquals(15L, afterWrong.intervalMinutes)
    }

    @Test
    fun mostFailedRankingRespectsThresholdTieBreakersAndLimit() {
        fun q(id: Long, wrong: Int, total: Int, lastWrongAt: Long?): StudyQuestion = StudyQuestion(
            id = id,
            deckId = 1L,
            type = QuestionType.TRUE_FALSE,
            prompt = "P$id",
            payload = QuestionPayload.TrueFalse(true),
            explanation = "E",
            nextReviewAt = 0L,
            intervalMinutes = 0L,
            easeFactor = 2.5f,
            repetitions = 0,
            lapses = wrong,
            lastReviewedAt = lastWrongAt,
            lastResultCorrect = false,
            totalAttempts = total,
            wrongCount = wrong,
            lastWrongAt = lastWrongAt
        )

        val list = listOf(
            q(1L, wrong = 1, total = 1, lastWrongAt = 999L),   // < 3 attempts -> excluded!
            q(2L, wrong = 0, total = 5, lastWrongAt = null),   // 0 errors -> excluded!
            q(3L, wrong = 2, total = 4, lastWrongAt = 500L),   // 50% (2 errors)
            q(4L, wrong = 5, total = 10, lastWrongAt = 100L),  // 50% (5 errors -> beats id=3)
            q(5L, wrong = 4, total = 10, lastWrongAt = 300L),  // 40%
            q(6L, wrong = 3, total = 3, lastWrongAt = 200L),   // 100% (3 errors)
            q(7L, wrong = 2, total = 4, lastWrongAt = 800L),   // 50% (2 errors, more recent than id=3)
            q(8L, wrong = 1, total = 5, lastWrongAt = 900L)    // 20% (6th eligible -> dropped by top-5 cap)
        )

        val ranked = SpacedRepetitionEngine.rankMostFailedQuestions(list)
        assertEquals(listOf(6L, 4L, 7L, 3L, 5L), ranked.map { it.id })
    }

    @Test
    fun smartQuizSelectionPrioritizesFailedThenUnseenAndRespectsLimit() {
        fun entity(
            id: Long,
            attempts: Int,
            lastCorrect: Boolean?,
            lapses: Int = 0,
            reps: Int = 0
        ) = QuestionEntity(
            id = id,
            deckId = 1L,
            type = "true_false",
            prompt = "Q$id",
            payloadJson = "{}",
            explanation = "E",
            nextReviewAt = 0L,
            totalAttempts = attempts,
            lastResultCorrect = lastCorrect,
            lapses = lapses,
            repetitions = reps
        )

        val candidates = listOf(
            entity(1L, attempts = 3, lastCorrect = true, reps = 2),   // review tier
            entity(2L, attempts = 0, lastCorrect = null),             // unseen tier
            entity(3L, attempts = 2, lastCorrect = false, lapses = 1),// failed tier
            entity(4L, attempts = 0, lastCorrect = null),             // unseen tier
            entity(5L, attempts = 4, lastCorrect = true, reps = 1)    // review tier
        )

        val picked3 = SpacedRepetitionEngine.selectSmartQuestionsForQuiz(candidates, limit = 3)
        assertEquals(3, picked3.size)
        // First item must be the failed question (id=3)
        assertEquals(3L, picked3.first().id)
        // Next two items must be the unseen questions (id=2 and id=4)
        assertEquals(setOf(2L, 4L), picked3.drop(1).map { it.id }.toSet())
    }

    @Test
    fun smartQuizSelectionFillsFullDeckSizeWhenActiveCountWithinLimit() {
        val now = 1_700_000_000_000L
        val fourQuestions = listOf(
            QuestionEntity(1L, 1L, "true_false", "Q1", "{}", "E", nextReviewAt = now + 60_000L, totalAttempts = 1, lastResultCorrect = true, repetitions = 1),
            QuestionEntity(2L, 1L, "true_false", "Q2", "{}", "E", nextReviewAt = now + 60_000L, totalAttempts = 1, lastResultCorrect = true, repetitions = 1),
            QuestionEntity(3L, 1L, "true_false", "Q3", "{}", "E", nextReviewAt = now - 1_000L, totalAttempts = 1, lastResultCorrect = false, lapses = 1, repetitions = 0),
            QuestionEntity(4L, 1L, "true_false", "Q4", "{}", "E", nextReviewAt = 0L, totalAttempts = 0)
        )
        val selected = SpacedRepetitionEngine.selectSmartQuestionsForQuiz(fourQuestions, limit = 10, nowMillis = now)
        assertEquals(4, selected.size)
        assertEquals(3L, selected[0].id)
        assertEquals(4L, selected[1].id)
        assertEquals(setOf(1L, 2L), selected.drop(2).map { it.id }.toSet())
    }

    @Test
    fun exportRoundTripPreservesAllQuestionTypesAndSanitizesFileName() {
        val parsed = JsonDeckImporter.parseDeck(JsonDeckImporter.SAMPLE_TEMPLATE_JSON).getOrThrow()
        val domainQuestions = parsed.questions.mapIndexed { idx, pq ->
            StudyQuestion(
                id = idx.toLong() + 1L,
                deckId = 1L,
                type = pq.type,
                prompt = pq.prompt,
                payload = JsonDeckImporter.deserializePayload(pq.type, pq.payloadJson),
                explanation = pq.explanation,
                nextReviewAt = 0L,
                intervalMinutes = 0L,
                easeFactor = 2.5f,
                repetitions = 0,
                lapses = 0,
                lastReviewedAt = null,
                lastResultCorrect = null
            )
        }
        val exportedJson = JsonDeckImporter.exportDeckToJson(
            title = parsed.title,
            description = parsed.description,
            questions = domainQuestions
        )
        val reimported = JsonDeckImporter.parseDeck(exportedJson).getOrThrow()
        assertEquals(parsed.title, reimported.title)
        assertEquals(parsed.description, reimported.description)
        assertEquals(parsed.questions.size, reimported.questions.size)
        parsed.questions.forEachIndexed { idx, original ->
            assertEquals(original.type, reimported.questions[idx].type)
            assertEquals(original.prompt, reimported.questions[idx].prompt)
            assertEquals(original.explanation, reimported.questions[idx].explanation)
            assertEquals(
                JsonDeckImporter.deserializePayload(original.type, original.payloadJson),
                JsonDeckImporter.deserializePayload(reimported.questions[idx].type, reimported.questions[idx].payloadJson)
            )
        }
        assertEquals("biologia_celular.json", JsonDeckImporter.buildSuggestedFileName("Biología Celular"))
    }

    @Test
    fun availableQuestionCountOptionsBoundToDeckSize() {
        assertEquals(listOf(4), SpacedRepetitionEngine.availableQuestionCountOptions(4))
        assertEquals(listOf(10, 15), SpacedRepetitionEngine.availableQuestionCountOptions(15))
        assertEquals(listOf(10, 20), SpacedRepetitionEngine.availableQuestionCountOptions(20))
        assertEquals(listOf(10, 20, 25), SpacedRepetitionEngine.availableQuestionCountOptions(25))
        assertEquals(listOf(10, 20, 30), SpacedRepetitionEngine.availableQuestionCountOptions(200))
    }

    @Test
    fun deckSearchMatchesTitleOnlyAccentInsensitive() {
        val bioParsed = JsonDeckImporter.parseDeck(JsonDeckImporter.SAMPLE_TEMPLATE_JSON).getOrThrow()

        // Accent-insensitive title match
        assertTrue(
            DeckSearchEngine.matchesTitle(
                title = bioParsed.title,
                normalizedTokens = DeckSearchEngine.tokenize("biologia")
            )
        )
        // Multi-word title match
        assertTrue(
            DeckSearchEngine.matchesTitle(
                title = bioParsed.title,
                normalizedTokens = DeckSearchEngine.tokenize("biologia celula")
            )
        )
        // Must NOT match description or question content words not in title
        assertFalse(
            DeckSearchEngine.matchesTitle(
                title = bioParsed.title,
                normalizedTokens = DeckSearchEngine.tokenize("mitocondria")
            )
        )
        assertFalse(
            DeckSearchEngine.matchesTitle(
                title = bioParsed.title,
                normalizedTokens = DeckSearchEngine.tokenize("programacion")
            )
        )
    }

    @Test
    fun dontKnowAlwaysCountsAsMiss() {
        val deck = JsonDeckImporter.parseDeck(JsonDeckImporter.SAMPLE_TEMPLATE_JSON).getOrThrow()
        val parsed = deck.questions[0]
        val question = StudyQuestion(
            id = 1L, deckId = 1L, type = parsed.type, prompt = parsed.prompt,
            payload = JsonDeckImporter.deserializePayload(parsed.type, parsed.payloadJson),
            explanation = parsed.explanation, nextReviewAt = 0L, intervalMinutes = 0L,
            easeFactor = 2.5f, repetitions = 0, lapses = 0, lastReviewedAt = null, lastResultCorrect = null
        )
        val result = QuizEvaluator.evaluate(question, UserAnswer.DontKnow)
        assertFalse(result.isCorrect)
        assertEquals(parsed.explanation, result.explanation)
        assertTrue(result.correctSummary.isNotBlank())
    }

    @Test
    fun importAcceptsMarkdownFenceAndReadsGroup() {
        val withGroup = JsonDeckImporter.SAMPLE_TEMPLATE_JSON.replaceFirst("{", "{\n  \"group\": \"Redes\",")
        val fenced = "```json\n$withGroup\n```"
        val parsed = JsonDeckImporter.parseDeck(fenced).getOrThrow()
        assertEquals("Biología Celular", parsed.title)
        assertEquals("Redes", parsed.group)
    }

    @Test
    fun syntaxErrorsPointToTheBrokenQuestion() {
        val broken = """{"title": "X", "questions": [{"type": "true_false", "prompt": "ok", "correctAnswer": true}, {"type": "true_false" "prompt": "sin coma"}]}"""
        val message = JsonDeckImporter.parseDeck(broken).exceptionOrNull()?.message.orEmpty()
        assertTrue(message, message.startsWith("JSON mal formado en la pregunta #2"))
    }

    @Test
    fun questionErrorsQuoteThePrompt() {
        val missingAnswer = """{"title": "X", "questions": [{"type": "single_choice", "prompt": "¿Capital de Francia?", "options": ["París", "Roma"]}]}"""
        val message = JsonDeckImporter.parseDeck(missingAnswer).exceptionOrNull()?.message.orEmpty()
        assertTrue(message, message.contains("Pregunta #1"))
        assertTrue(message, message.contains("¿Capital de Francia?"))
    }
}
