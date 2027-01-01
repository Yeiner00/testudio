package io.github.yeiner00.testudio

import io.github.yeiner00.testudio.data.local.QuestionEntity
import io.github.yeiner00.testudio.data.model.MatchingPair
import io.github.yeiner00.testudio.data.model.QuestionPayload
import io.github.yeiner00.testudio.data.model.QuestionType
import io.github.yeiner00.testudio.data.model.StudyQuestion
import io.github.yeiner00.testudio.data.model.UserAnswer
import io.github.yeiner00.testudio.domain.CourseMap
import io.github.yeiner00.testudio.domain.DeckSearchEngine
import io.github.yeiner00.testudio.domain.DeckUnit
import io.github.yeiner00.testudio.domain.JsonDeckImporter
import io.github.yeiner00.testudio.domain.QuizEvaluator
import io.github.yeiner00.testudio.domain.SpacedRepetitionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TestudioCoreUnitTest {

    @Test
    fun publicExampleCoversEveryQuestionTypeAndUnit() {
        val file = java.io.File("../play-store/sistema-solar.json")
        val deck = JsonDeckImporter.parseDeck(file.inputStream().use(JsonDeckImporter::readFile)).getOrThrow()
        assertEquals(20, deck.questions.size)
        assertEquals(4, deck.units.size)
        assertEquals(QuestionType.entries.toSet(), deck.questions.map { it.type }.toSet())
        assertEquals(deck.units.associate { it.name to 5 }, deck.questions.groupingBy { it.unit }.eachCount())
        deck.questions.forEach {
            assertTrue(it.explanation.isNotBlank())
            JsonDeckImporter.deserializePayload(it.type, it.payloadJson)
        }
    }

    @Test
    fun bothPreloadedDecksAreShortCoursesWithoutMatching() {
        val deck1 = JsonDeckImporter.parseDeck(JsonDeckImporter.SAMPLE_TEMPLATE_JSON).getOrThrow()
        assertEquals("Biología Celular", deck1.title)
        assertEquals(
            listOf(QuestionType.SINGLE_CHOICE, QuestionType.TRUE_FALSE, QuestionType.SINGLE_CHOICE, QuestionType.MULTIPLE_CHOICE),
            deck1.questions.map { it.type }
        )
        assertEquals(listOf("Organelos", "Organelos", "Organelos", "Material genético"), deck1.questions.map { it.unit })
        assertEquals(listOf(1, 2, 3, 2), deck1.questions.map { it.level })

        val deck2 = JsonDeckImporter.parseDeck(JsonDeckImporter.SECOND_PRELOADED_DECK_JSON).getOrThrow()
        assertEquals("Fundamentos de Programación", deck2.title)
        assertEquals(4, deck2.questions.size)
        assertTrue(deck2.questions.all { it.unit.isNotBlank() })

        val allQuestions = deck1.questions + deck2.questions
        assertFalse(allQuestions.any { it.type == QuestionType.MATCHING })
    }

    @Test
    fun importReadsUnitAndLevelWithDefaultsAndNames() {
        val json = """{"title": "X", "questions": [
            {"type": "true_false", "prompt": "a", "correctAnswer": true},
            {"type": "true_false", "unidad": "Bases", "nivel": "aplicación", "prompt": "b", "correctAnswer": true},
            {"type": "true_false", "unit": "Bases", "level": 2, "prompt": "c", "correctAnswer": false}
        ]}"""
        val parsed = JsonDeckImporter.parseDeck(json).getOrThrow()
        assertEquals(listOf("", "Bases", "Bases"), parsed.questions.map { it.unit })
        assertEquals(listOf(1, 3, 2), parsed.questions.map { it.level })

        val badLevel = """{"title": "X", "questions": [{"type": "true_false", "level": 7, "prompt": "a", "correctAnswer": true}]}"""
        val message = JsonDeckImporter.parseDeck(badLevel).exceptionOrNull()?.message.orEmpty()
        assertTrue(message, message.contains("\"level\""))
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
    fun earlyCorrectReviewKeepsTheSchedule() {
        val now = 1_700_000_000_000L
        val learned = QuestionEntity(
            id = 1L, deckId = 1L, type = "true_false", prompt = "Q", payloadJson = "{}", explanation = "E",
            nextReviewAt = now + 5L * 24L * 60L * 60_000L, intervalMinutes = 7L * 24L * 60L,
            easeFactor = 2.5f, repetitions = 3, totalAttempts = 3, lastResultCorrect = true
        )
        val early = SpacedRepetitionEngine.scheduleNext(learned, isCorrect = true, nowMillis = now)
        assertEquals(learned.nextReviewAt, early.nextReviewAt)
        assertEquals(learned.intervalMinutes, early.intervalMinutes)
        assertEquals(learned.repetitions, early.repetitions)
        assertEquals(learned.easeFactor, early.easeFactor)
        assertEquals(4, early.totalAttempts)

        // A miss is real information even when early: it still counts as a lapse.
        val earlyMiss = SpacedRepetitionEngine.scheduleNext(learned, isCorrect = false, nowMillis = now)
        assertEquals(0, earlyMiss.repetitions)
        assertEquals(1, earlyMiss.lapses)

        // On time, a correct answer stretches the interval as usual.
        val onTime = SpacedRepetitionEngine.scheduleNext(learned, isCorrect = true, nowMillis = learned.nextReviewAt)
        assertTrue(onTime.intervalMinutes > learned.intervalMinutes)
        assertEquals(4, onTime.repetitions)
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

    private val selectionNow = 1_700_000_000_000L

    private fun newQ(id: Long, unit: String = "", level: Int = 1) = QuestionEntity(
        id = id, deckId = 1L, type = "true_false", prompt = "Q$id", payloadJson = "{}", explanation = "E",
        nextReviewAt = 0L, unit = unit, level = level
    )

    private fun failedQ(id: Long, due: Boolean = true, wrongAt: Long = id) = QuestionEntity(
        id = id, deckId = 1L, type = "true_false", prompt = "Q$id", payloadJson = "{}", explanation = "E",
        nextReviewAt = if (due) selectionNow - 1_000L else selectionNow + 60_000L,
        totalAttempts = 1, lastResultCorrect = false, lapses = 1, repetitions = 0, wrongCount = 1, lastWrongAt = wrongAt
    )

    private fun learnedQ(id: Long, due: Boolean, ease: Float = 2.5f) = QuestionEntity(
        id = id, deckId = 1L, type = "true_false", prompt = "Q$id", payloadJson = "{}", explanation = "E",
        nextReviewAt = if (due) selectionNow - 1_000L else selectionNow + 86_400_000L,
        totalAttempts = 2, lastResultCorrect = true, repetitions = 2, easeFactor = ease
    )

    private fun select(candidates: List<QuestionEntity>, limit: Int = 10) =
        SpacedRepetitionEngine.selectSmartQuestionsForQuiz(candidates, limit, selectionNow, kotlin.random.Random(7))

    @Test
    fun sessionMixesNewReinforcementAndReviewWithCaps() {
        val news = (1L..20L).map { newQ(it) }
        val failed = (101L..110L).map { failedQ(it) }
        val reviews = (201L..203L).map { learnedQ(it, due = true) }

        val picked = select(news + failed + reviews)
        assertEquals(10, picked.size)
        assertEquals(4, picked.count { it.id in 1L..20L })
        assertEquals(3, picked.count { it.id in 101L..110L })
        assertEquals(3, picked.count { it.id in 201L..203L })
        // Oldest failures come back first.
        assertEquals(setOf(101L, 102L, 103L), picked.filter { it.id in 101L..110L }.map { it.id }.toSet())
        assertEquals(picked.size, picked.map { it.id }.toSet().size)
    }

    @Test
    fun tenFailedDoNotRetakeTheWholeSession() {
        val news = (1L..70L).map { newQ(it) }
        val failed = (101L..110L).map { failedQ(it) }

        val picked = select(news + failed)
        assertEquals(10, picked.size)
        assertEquals(3, picked.count { it.id >= 101L })
        assertEquals(7, picked.count { it.id <= 70L })
    }

    @Test
    fun newQuestionsFollowCourseOrder() {
        // File order (id): unit B appears first, so it is taught first; inside it, level 1 → 3.
        val candidates = listOf(
            newQ(1L, unit = "B", level = 3),
            newQ(2L, unit = "B", level = 1),
            newQ(3L, unit = "A", level = 1),
            newQ(4L, unit = "B", level = 2),
            newQ(5L, unit = "A", level = 2)
        )
        val picked = select(candidates, limit = 4)
        assertEquals(listOf(2L, 4L, 1L, 3L), picked.map { it.id })
    }

    @Test
    fun backlogSlowsDownNewQuestions() {
        val news = (1L..30L).map { newQ(it) }
        val failed = (101L..125L).map { failedQ(it) }

        val picked = select(news + failed)
        assertEquals(10, picked.size)
        assertEquals(2, picked.count { it.id <= 30L })
        assertEquals(8, picked.count { it.id >= 101L })
    }

    @Test
    fun afterTheWholeDeckReinforcementIsHalfAndEarlyPracticeTakesTheWeakest() {
        val failed = (101L..110L).map { failedQ(it) }
        val strong = (201L..240L).map { learnedQ(it, due = false, ease = 2.8f) }
        val weak = (301L..303L).map { learnedQ(it, due = false, ease = 1.5f) }

        val picked = select(failed + strong + weak)
        assertEquals(10, picked.size)
        assertEquals(5, picked.count { it.id in 101L..110L })
        assertTrue(picked.map { it.id }.containsAll(listOf(301L, 302L, 303L)))
    }

    @Test
    fun practiceWithNothingDuePrefersLearnedOverJustFailed() {
        val waitingFailed = (101L..110L).map { failedQ(it, due = false) }
        val learned = (201L..230L).map { learnedQ(it, due = false) }

        val picked = select(waitingFailed + learned)
        assertEquals(10, picked.size)
        assertTrue(picked.all { it.id >= 201L })
    }

    @Test
    fun smallDeckIsFullyUsedWhenLimitIsLarger() {
        val candidates = listOf(
            learnedQ(1L, due = false),
            learnedQ(2L, due = false),
            failedQ(3L),
            newQ(4L)
        )
        val picked = select(candidates, limit = 10)
        assertEquals(setOf(1L, 2L, 3L, 4L), picked.map { it.id }.toSet())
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
                lastResultCorrect = null,
                unit = pq.unit,
                level = pq.level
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
            assertEquals(original.unit, reimported.questions[idx].unit)
            assertEquals(original.level, reimported.questions[idx].level)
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

    @Test
    fun unitIntrosAreReadAsTextOrListAndSkipEmptyOnes() {
        val json = """
            {"title": "X",
             "units": [
               {"name": "Uno", "intro": ["Idea A", " ", "Idea B"]},
               {"nombre": "Dos", "intro": "Solo una idea"},
               {"name": "Tres"},
               {"name": "Uno", "intro": "Repetida"}
             ],
             "questions": [
               {"type": "true_false", "unit": "Uno", "prompt": "p1", "correctAnswer": true},
               {"type": "true_false", "unit": "Dos", "prompt": "p2", "correctAnswer": false}
             ]}
        """.trimIndent()
        val parsed = JsonDeckImporter.parseDeck(json).getOrThrow()
        assertEquals(listOf(DeckUnit("Uno", "Idea A\nIdea B"), DeckUnit("Dos", "Solo una idea")), parsed.units)

        val notAList = """{"title": "X", "units": "Uno", "questions": [{"type": "true_false", "prompt": "p", "correctAnswer": true}]}"""
        val message = JsonDeckImporter.parseDeck(notAList).exceptionOrNull()?.message.orEmpty()
        assertTrue(message, message.contains("\"units\""))
    }

    @Test
    fun unitIntrosSurviveStorageAndExport() {
        val units = listOf(DeckUnit("Organelos", "Idea 1\nIdea 2"), DeckUnit("Material genético", "Una sola"))
        assertEquals(units, JsonDeckImporter.deserializeUnits(JsonDeckImporter.serializeUnits(units)))
        assertEquals("", JsonDeckImporter.serializeUnits(emptyList()))
        assertTrue(JsonDeckImporter.deserializeUnits("").isEmpty())
        assertTrue(JsonDeckImporter.deserializeUnits("no es json").isEmpty())

        val sample = JsonDeckImporter.parseDeck(JsonDeckImporter.SAMPLE_TEMPLATE_JSON).getOrThrow()
        assertEquals(listOf("Organelos", "Material genético"), sample.units.map { it.name })
        val questions = sample.questions.mapIndexed { index, q ->
            StudyQuestion(
                id = index + 1L, deckId = 1L, type = q.type, prompt = q.prompt,
                payload = JsonDeckImporter.deserializePayload(q.type, q.payloadJson),
                explanation = q.explanation, nextReviewAt = 0L, intervalMinutes = 0L, easeFactor = 2.5f,
                repetitions = 0, lapses = 0, lastReviewedAt = null, lastResultCorrect = null,
                unit = q.unit, level = q.level
            )
        }
        val exported = JsonDeckImporter.exportDeckToJson(sample.title, sample.description, questions, units = sample.units)
        assertEquals(sample.units, JsonDeckImporter.parseDeck(exported).getOrThrow().units)
    }

    @Test
    fun courseMapFollowsTeachingOrderAndCountsProgress() {
        val now = 1_000_000L
        fun q(id: Long, unit: String, level: Int, attempts: Int = 0, lastCorrect: Boolean? = null, included: Boolean = true) =
            QuestionEntity(
                id = id, deckId = 1L, type = "true_false", prompt = "Q$id", payloadJson = "{}", explanation = "E",
                nextReviewAt = now, unit = unit, level = level, totalAttempts = attempts,
                lastResultCorrect = lastCorrect, repetitions = if (lastCorrect == true) 1 else 0,
                lapses = if (lastCorrect == false) 1 else 0, isIncluded = included
            )
        val questions = listOf(
            q(5, "Redes", 2),
            q(1, "Bases", 1, attempts = 1, lastCorrect = true),
            q(2, "Bases", 2, attempts = 2, lastCorrect = false),
            q(3, "Bases", 3, attempts = 1, lastCorrect = true),
            q(4, "Redes", 1, attempts = 1, lastCorrect = true),
            q(6, "Excluida", 1, included = false)
        )
        val map = CourseMap.build(questions, listOf(DeckUnit("Redes", "Intro de redes")))

        assertEquals(listOf("Bases", "Redes"), map.units.map { it.name })
        val bases = map.units[0]
        assertEquals(3, bases.total)
        assertEquals(3, bases.seen)
        assertEquals(2, bases.learned)
        assertEquals(1, bases.toReinforce)
        assertEquals(listOf(1, 2, 3), bases.levels.map { it.level })
        assertEquals(listOf(1, 0, 1), bases.levels.map { it.learned })
        assertEquals("", bases.intro)

        val redes = map.units[1]
        assertEquals(2, redes.total)
        assertEquals(1, redes.seen)
        assertEquals("Intro de redes", redes.intro)
        // New questions come next from "Redes", the first unit not fully seen.
        assertEquals(2, map.currentPosition)
        assertTrue(map.hasIntros)

        val allSeen = CourseMap.build(questions.filter { it.id != 5L }, emptyList())
        assertEquals(null, allSeen.currentPosition)

        val noUnits = CourseMap.build(listOf(q(1, "", 1)), emptyList())
        assertTrue(noUnits.isEmpty)
    }
}
