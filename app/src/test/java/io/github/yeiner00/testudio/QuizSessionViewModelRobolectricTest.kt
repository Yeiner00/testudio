package io.github.yeiner00.testudio

import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.yeiner00.testudio.data.local.DeckEntity
import io.github.yeiner00.testudio.data.local.TestudioDatabase
import io.github.yeiner00.testudio.data.local.QuestionEntity
import io.github.yeiner00.testudio.data.model.UserAnswer
import io.github.yeiner00.testudio.data.repository.QuizRepository
import io.github.yeiner00.testudio.domain.JsonDeckImporter
import io.github.yeiner00.testudio.ui.screens.AvailabilityFilter
import io.github.yeiner00.testudio.ui.screens.DeckPrepViewModel
import io.github.yeiner00.testudio.ui.screens.FlaggedQuestionsViewModel
import io.github.yeiner00.testudio.ui.screens.QuizSessionViewModel
import io.github.yeiner00.testudio.ui.screens.SessionInterstitial
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuizSessionViewModelRobolectricTest {

    private lateinit var database: TestudioDatabase
    private lateinit var repository: QuizRepository
    private var deckId: Long = 0L
    private lateinit var questionIds: List<Long>

    @Before
    fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, TestudioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = QuizRepository(
            deckDao = database.deckDao(),
            questionDao = database.questionDao(),
            studySessionDao = database.studySessionDao()
        )
        val parsed = JsonDeckImporter.parseDeck(JsonDeckImporter.SAMPLE_TEMPLATE_JSON).getOrThrow()
        deckId = database.questionDao().insertDeckWithQuestions(
            deckDao = database.deckDao(),
            deck = DeckEntity(title = parsed.title, description = parsed.description, createdAt = 1_000L)
        ) { createdDeckId ->
            parsed.questions.take(2).map { q ->
                QuestionEntity(
                    deckId = createdDeckId,
                    type = q.type.storageKey,
                    prompt = q.prompt,
                    payloadJson = q.payloadJson,
                    explanation = q.explanation,
                    nextReviewAt = 1_000L
                )
            }
        }
        questionIds = database.questionDao().getQuestionsForDeck(deckId).map { it.id }
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun waitUntil(timeoutMs: Long = 3_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (predicate()) return
            Thread.sleep(15)
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Condition timed out", predicate())
    }

    @Test
    fun previousQuestionEntersReadOnlyReviewAndPreservesDrafts() {
        val viewModel = QuizSessionViewModel(
            deckId = deckId,
            initialQuestionIds = questionIds,
            repository = repository
        )

        waitUntil { !viewModel.uiState.value.isLoading }
        // Choice options get a display order that is a permutation of their original indices.
        assertEquals(setOf(0, 1, 2, 3), viewModel.uiState.value.optionOrderBySlot[0]!!.toSet())
        assertNull(viewModel.uiState.value.optionOrderBySlot[1])
        assertFalse(viewModel.uiState.value.canGoPrevious)
        assertFalse(viewModel.uiState.value.canGoForward)
        assertEquals(0, viewModel.uiState.value.currentIndex)

        // Trying to move forward on unanswered Q1 must be a no-op
        viewModel.forwardQuestion()
        assertEquals(0, viewModel.uiState.value.currentIndex)

        // Answer Q1 blindly via Continuar (revealed = false)
        viewModel.selectSingleChoice(1)
        viewModel.continueWithoutFeedback()
        waitUntil { viewModel.uiState.value.currentIndex == 1 }

        assertTrue(viewModel.uiState.value.canGoPrevious)
        assertFalse(viewModel.uiState.value.canGoForward)
        assertEquals(1, viewModel.uiState.value.records.size)

        // Pick a draft answer on Q2 without submitting yet, then navigate back to Q1
        viewModel.selectTrueFalse(false)
        assertEquals(UserAnswer.TrueFalse(false), viewModel.uiState.value.currentAnswer)

        viewModel.previousQuestion()
        val reviewBlindState = viewModel.uiState.value
        assertEquals(0, reviewBlindState.currentIndex)
        assertTrue(reviewBlindState.canGoForward)
        assertTrue(reviewBlindState.isReviewingAnswered)
        assertNull(reviewBlindState.currentEvaluation)
        assertEquals(UserAnswer.SingleChoice(1), reviewBlindState.currentAnswer)
        assertFalse(viewModel.canSubmitCurrent())

        // Attempted edits in review mode must be ignored
        viewModel.selectSingleChoice(0)
        viewModel.revealAnswer()
        assertEquals(UserAnswer.SingleChoice(1), viewModel.uiState.value.currentAnswer)
        assertEquals(1, viewModel.uiState.value.records.size)

        // Returning forward to Q2 via forwardQuestion() restores Q2's draft answer and disables forward arrow again
        viewModel.forwardQuestion()
        val backOnQ2 = viewModel.uiState.value
        assertEquals(1, backOnQ2.currentIndex)
        assertFalse(backOnQ2.canGoForward)
        assertFalse(backOnQ2.isReviewingAnswered)
        assertNull(backOnQ2.currentEvaluation)
        assertEquals(UserAnswer.TrueFalse(false), backOnQ2.currentAnswer)

        // Submit Q2 with Mostrar (revealed = true), advance logic check
        viewModel.revealAnswer()
        waitUntil { viewModel.uiState.value.currentEvaluation != null }
        assertNotNull(viewModel.uiState.value.currentEvaluation)
        assertTrue(viewModel.uiState.value.isReviewingAnswered)
        assertEquals(2, viewModel.uiState.value.records.size)

        // Step back to Q1 and forward to Q2: Q2 keeps its revealed evaluation
        viewModel.previousQuestion()
        assertEquals(0, viewModel.uiState.value.currentIndex)
        assertTrue(viewModel.uiState.value.canGoForward)
        viewModel.forwardQuestion()
        assertEquals(1, viewModel.uiState.value.currentIndex)
        assertFalse(viewModel.uiState.value.canGoForward)
        assertNotNull(viewModel.uiState.value.currentEvaluation)
        assertTrue(viewModel.uiState.value.isReviewingAnswered)
    }

    @Test
    fun blindAnswerCanBeRevealedLaterAndDontKnowCountsAsMiss() {
        val viewModel = QuizSessionViewModel(
            deckId = deckId,
            initialQuestionIds = questionIds,
            repository = repository
        )
        waitUntil { !viewModel.uiState.value.isLoading }

        // Q1 answered with "Continuar": no feedback yet.
        viewModel.selectSingleChoice(1)
        viewModel.continueWithoutFeedback()
        waitUntil { viewModel.uiState.value.currentIndex == 1 }

        // Back on Q1 the answer can still be revealed, without changing the result.
        viewModel.previousQuestion()
        assertNull(viewModel.uiState.value.currentEvaluation)
        viewModel.revealReviewedAnswer()
        val revealed = viewModel.uiState.value
        assertNotNull(revealed.currentEvaluation)
        assertEquals(UserAnswer.SingleChoice(1), revealed.currentAnswer)
        assertEquals(1, revealed.records.size)
        assertTrue(revealed.records.first().revealed)

        // Forward to Q2 and back again: Q1 keeps showing its answer.
        viewModel.forwardQuestion()
        viewModel.previousQuestion()
        assertNotNull(viewModel.uiState.value.currentEvaluation)

        // Q2: "No sé" reveals the answer immediately and counts as wrong.
        viewModel.forwardQuestion()
        val wrongBefore = viewModel.uiState.value.wrongCount
        viewModel.markDontKnow()
        waitUntil { viewModel.uiState.value.currentEvaluation != null }
        val afterDontKnow = viewModel.uiState.value
        assertEquals(UserAnswer.DontKnow, afterDontKnow.currentAnswer)
        assertFalse(afterDontKnow.currentEvaluation!!.isCorrect)
        assertTrue(afterDontKnow.isReviewingAnswered)
        assertEquals(2, afterDontKnow.records.size)
        assertEquals(wrongBefore + 1, afterDontKnow.wrongCount)
        assertTrue(afterDontKnow.missedRecords.any { it.userAnswer == UserAnswer.DontKnow })

        // The review is written to the database right after the state update.
        waitUntil {
            runBlocking { database.questionDao().getQuestionById(questionIds[1])!! }.lastResultCorrect == false
        }
    }

    @Test
    fun flaggingQuestionInQuizPersistsPerDeckAndIsolatesOtherDecks() {
        val secondDeckId = runBlocking {
            val parsed = JsonDeckImporter.parseDeck(JsonDeckImporter.SECOND_PRELOADED_DECK_JSON).getOrThrow()
            database.questionDao().insertDeckWithQuestions(
                deckDao = database.deckDao(),
                deck = DeckEntity(title = parsed.title, description = parsed.description, createdAt = 2_000L)
            ) { createdDeckId ->
                parsed.questions.take(1).map { q ->
                    QuestionEntity(
                        deckId = createdDeckId,
                        type = q.type.storageKey,
                        prompt = q.prompt,
                        payloadJson = q.payloadJson,
                        explanation = q.explanation,
                        nextReviewAt = 2_000L
                    )
                }
            }
        }

        val quizViewModel = QuizSessionViewModel(
            deckId = deckId,
            initialQuestionIds = questionIds,
            repository = repository
        )

        waitUntil { !quizViewModel.uiState.value.isLoading }
        assertFalse(quizViewModel.uiState.value.currentQuestion!!.isFlagged)

        // Flag Q1 during quiz
        quizViewModel.toggleFlagCurrent()
        assertTrue(quizViewModel.uiState.value.currentQuestion!!.isFlagged)

        waitUntil {
            runBlocking { repository.observeFlaggedQuestionsForDeck(deckId).first() }.size == 1
        }

        // Verify DeckWithStats tracks flaggedQuestions per deck without leaking to other decks
        val deckStats = runBlocking { repository.observeDecksWithStats().first() }
        val primaryStats = deckStats.first { it.id == deckId }
        val secondaryStats = deckStats.first { it.id == secondDeckId }
        assertEquals(1, primaryStats.flaggedQuestions)
        assertEquals(0, secondaryStats.flaggedQuestions)

        val flaggedVm = FlaggedQuestionsViewModel(deckId, repository)
        val otherFlaggedVm = FlaggedQuestionsViewModel(secondDeckId, repository)
        val collectJob: Job = CoroutineScope(Dispatchers.Main).launch {
            launch { flaggedVm.uiState.collect {} }
            launch { otherFlaggedVm.uiState.collect {} }
        }
        try {
            waitUntil {
                !flaggedVm.uiState.value.isLoading &&
                    flaggedVm.uiState.value.totalFlaggedCount == 1 &&
                    !otherFlaggedVm.uiState.value.isLoading
            }
            assertEquals("Biología Celular", flaggedVm.uiState.value.deckTitle)
            assertEquals(0, otherFlaggedVm.uiState.value.totalFlaggedCount)

            val launchPayload = flaggedVm.launchPayloadForVisible()
            assertNotNull(launchPayload)
            assertEquals(deckId, launchPayload!!.first)
            assertEquals(listOf(questionIds.first()), launchPayload.second)

            // Also verify DeckPrepViewModel reflects isFlagged in Edit Deck list and allows toggling
            val prepVm = DeckPrepViewModel(deckId, repository)
            val prepCollectJob = CoroutineScope(Dispatchers.Main).launch {
                prepVm.uiState.collect {}
            }
            try {
                waitUntil { prepVm.uiState.value.visibleQuestions.size == 2 }
                assertEquals(1, prepVm.uiState.value.flaggedCount)
                assertTrue(prepVm.uiState.value.visibleQuestions.first { it.id == questionIds.first() }.isFlagged)
                assertFalse(prepVm.uiState.value.visibleQuestions.first { it.id == questionIds[1] }.isFlagged)

                prepVm.setAvailabilityFilter(AvailabilityFilter.FLAGGED)
                waitUntil { prepVm.uiState.value.visibleQuestions.size == 1 }
                assertEquals(questionIds.first(), prepVm.uiState.value.visibleQuestions.first().id)

                val q2 = runBlocking { repository.getQuestionsByIds(listOf(questionIds[1])) }.first()
                prepVm.toggleQuestionFlagged(q2)
                waitUntil { prepVm.uiState.value.flaggedCount == 2 }
            } finally {
                prepCollectJob.cancel()
            }

            // Unflag from the per-deck Flagged view
            flaggedVm.unflagQuestion(questionIds.first())
            waitUntil { flaggedVm.uiState.value.totalFlaggedCount == 1 }
        } finally {
            collectJob.cancel()
        }
    }

    @Test
    fun recordAnswerKeepsFlagAndInclusionAndUpdatesReviewState() = runBlocking {
        val questionId = questionIds.first()
        repository.setQuestionFlagged(questionId, true)
        repository.setQuestionIncluded(questionId, false)

        repository.recordAnswer(questionId, isCorrect = false, nowMillis = 5_000L)

        val updated = database.questionDao().getQuestionById(questionId)!!
        assertTrue(updated.isFlagged)
        assertFalse(updated.isIncluded)
        assertEquals(1, updated.totalAttempts)
        assertEquals(1, updated.wrongCount)
        assertEquals(1, updated.lapses)
        assertEquals(false, updated.lastResultCorrect)
        assertEquals(5_000L, updated.lastWrongAt)
    }

    @Test
    fun concurrentSeedingInsertsPreloadedDecksOnlyOnce() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val freshDb = Room.inMemoryDatabaseBuilder(context, TestudioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val freshRepository = QuizRepository(
                deckDao = freshDb.deckDao(),
                questionDao = freshDb.questionDao(),
                studySessionDao = freshDb.studySessionDao()
            )
            // Simulates the Activity being recreated (e.g. rotation) while seeding is running.
            val first = launch(Dispatchers.Default) { freshRepository.ensurePreloadedDecksSeeded(context) }
            val second = launch(Dispatchers.Default) { freshRepository.ensurePreloadedDecksSeeded(context) }
            first.join()
            second.join()

            assertTrue(freshRepository.isSeeded.value)
            assertEquals(2, freshDb.deckDao().observeDecksWithStats().first().size)
        } finally {
            freshDb.close()
        }
    }

    @Test
    fun deckDetailsRanksOnlyQuestionsWithEnoughFailedAttempts() = runBlocking {
        val failing = questionIds[0]
        val tooFewAttempts = questionIds[1]
        repeat(3) { repository.recordAnswer(failing, isCorrect = false, nowMillis = 10_000L + it) }
        repeat(2) { repository.recordAnswer(tooFewAttempts, isCorrect = false, nowMillis = 20_000L + it) }

        val details = repository.observeDeckDetails(deckId).first()

        assertEquals(listOf(failing), details.mostFailedQuestions.map { it.id })
    }

    @Test
    fun missedQuestionsComeBackOnceAtTheEndWithoutChangingGradeOrSchedule() {
        val viewModel = QuizSessionViewModel(deckId, questionIds, repository)
        waitUntil { !viewModel.uiState.value.isLoading }

        // Q1 wrong (correct option is 1), with feedback.
        viewModel.selectSingleChoice(0)
        viewModel.revealAnswer()
        waitUntil { viewModel.uiState.value.currentEvaluation != null }
        assertFalse(viewModel.uiState.value.nextStartsRetryRound)
        viewModel.nextQuestion()

        // Q2 right (the statement is false).
        viewModel.selectTrueFalse(false)
        viewModel.revealAnswer()
        waitUntil { viewModel.uiState.value.currentEvaluation != null }
        assertTrue(viewModel.uiState.value.nextStartsRetryRound)
        viewModel.nextQuestion()

        val retryStart = viewModel.uiState.value
        assertFalse(retryStart.isCompleted)
        assertEquals(2, retryStart.currentIndex)
        assertEquals(3, retryStart.totalCount)
        assertEquals(questionIds[0], retryStart.currentQuestion!!.id)
        assertEquals(SessionInterstitial.RetryRound(1), retryStart.activeInterstitial)

        // Nothing can be answered while the interstitial is shown.
        viewModel.selectSingleChoice(1)
        assertNull(viewModel.uiState.value.currentAnswer)
        assertFalse(viewModel.canSubmitCurrent())
        viewModel.dismissInterstitial()
        assertNull(viewModel.uiState.value.activeInterstitial)
        assertEquals(setOf(0, 1, 2, 3), viewModel.uiState.value.optionOrderBySlot[2]!!.toSet())

        viewModel.selectSingleChoice(1)
        viewModel.revealAnswer()
        waitUntil { viewModel.uiState.value.currentEvaluation != null }
        val afterRetry = viewModel.uiState.value
        assertTrue(afterRetry.currentEvaluation!!.isCorrect)
        assertTrue(afterRetry.isRetrySlot)
        // The grade counts first attempts only.
        assertEquals(1, afterRetry.correctCount)
        assertEquals(1, afterRetry.wrongCount)
        assertEquals(50, afterRetry.accuracyPercent)
        assertEquals(1, afterRetry.missedRecords.size)
        assertEquals(setOf(questionIds[0]), afterRetry.recoveredQuestionIds)
        assertFalse(afterRetry.nextStartsRetryRound)

        // Going back to the first attempt shows that answer, not the retry.
        viewModel.previousQuestion()
        viewModel.previousQuestion()
        assertEquals(0, viewModel.uiState.value.currentIndex)
        assertEquals(UserAnswer.SingleChoice(0), viewModel.uiState.value.currentAnswer)
        viewModel.forwardQuestion()
        viewModel.forwardQuestion()
        assertEquals(UserAnswer.SingleChoice(1), viewModel.uiState.value.currentAnswer)
        viewModel.nextQuestion()
        assertTrue(viewModel.uiState.value.isCompleted)

        // The session is saved once, when the first pass ends, with first-attempt results.
        waitUntil { runBlocking { database.studySessionDao().observeSessionsForDeck(deckId).first() }.isNotEmpty() }
        shadowOf(Looper.getMainLooper()).idle()
        val sessions = runBlocking { database.studySessionDao().observeSessionsForDeck(deckId).first() }
        assertEquals(1, sessions.size)
        assertEquals(2, sessions.single().totalQuestions)
        assertEquals(1, sessions.single().correctCount)

        // The retry did not record a second attempt: the miss keeps its short wait.
        val q1 = runBlocking { database.questionDao().getQuestionById(questionIds[0])!! }
        assertEquals(1, q1.totalAttempts)
        assertEquals(false, q1.lastResultCorrect)
    }

    @Test
    fun tappingContinueTwiceDoesNotSkipAQuestionOrSaveTheSessionTwice() {
        val viewModel = QuizSessionViewModel(deckId, questionIds, repository)
        waitUntil { !viewModel.uiState.value.isLoading }
        viewModel.selectSingleChoice(1)
        viewModel.revealAnswer()
        waitUntil { viewModel.uiState.value.currentEvaluation != null }
        viewModel.nextQuestion()
        viewModel.nextQuestion()
        assertEquals(1, viewModel.uiState.value.currentIndex)
        assertFalse(viewModel.uiState.value.isCompleted)

        viewModel.selectTrueFalse(false)
        viewModel.revealAnswer()
        waitUntil { viewModel.uiState.value.currentEvaluation != null }
        viewModel.nextQuestion()
        viewModel.nextQuestion()
        assertTrue(viewModel.uiState.value.isCompleted)
        fun sessions() = runBlocking { database.studySessionDao().observeSessionsForDeck(deckId).first() }
        waitUntil { sessions().isNotEmpty() }
        Thread.sleep(200)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1, sessions().size)
    }

    @Test
    fun continuingBlindOnTheLastQuestionStartsTheRetryRoundOnlyAfterAMiss() {
        val allRight = QuizSessionViewModel(deckId, questionIds, repository)
        waitUntil { !allRight.uiState.value.isLoading }
        allRight.selectSingleChoice(1)
        allRight.continueWithoutFeedback()
        waitUntil { allRight.uiState.value.currentIndex == 1 }
        allRight.selectTrueFalse(false)
        allRight.continueWithoutFeedback()
        waitUntil { allRight.uiState.value.isCompleted }
        assertFalse(allRight.uiState.value.hasRetryRound)

        val oneMiss = QuizSessionViewModel(deckId, questionIds, repository)
        waitUntil { !oneMiss.uiState.value.isLoading }
        oneMiss.selectSingleChoice(1)
        oneMiss.continueWithoutFeedback()
        waitUntil { oneMiss.uiState.value.currentIndex == 1 }
        oneMiss.selectTrueFalse(true)
        oneMiss.continueWithoutFeedback()
        waitUntil { oneMiss.uiState.value.currentIndex == 2 }
        val state = oneMiss.uiState.value
        assertFalse(state.isCompleted)
        assertEquals(questionIds[1], state.currentQuestion!!.id)
        assertEquals(SessionInterstitial.RetryRound(1), state.activeInterstitial)
        assertNull(state.currentAnswer)
    }

    @Test
    fun newUnitsShowTheirIntroductionOnceBeforeTheirFirstQuestion() {
        val unitDeckId = runBlocking {
            repository.importDeckFromJson(JsonDeckImporter.SAMPLE_TEMPLATE_JSON).getOrThrow().first
        }
        val ids = runBlocking { database.questionDao().getQuestionsForDeck(unitDeckId).map { it.id } }
        // Sample deck: three "Organelos" questions, then one "Material genético".
        val viewModel = QuizSessionViewModel(unitDeckId, ids, repository)
        waitUntil { !viewModel.uiState.value.isLoading }

        val first = viewModel.uiState.value
        assertEquals(setOf(0, 3), first.interstitialBySlot.keys)
        val intro = first.activeInterstitial as SessionInterstitial.UnitIntro
        assertEquals("Organelos", intro.unit)
        assertTrue(intro.intro.contains("mitocondria"))
        assertFalse(viewModel.canSubmitCurrent())

        viewModel.dismissInterstitial()
        assertNull(viewModel.uiState.value.activeInterstitial)
        viewModel.selectSingleChoice(1)
        assertTrue(viewModel.canSubmitCurrent())

        // Once a unit has an answered question it is no longer new: only the other intro is left.
        runBlocking { repository.recordAnswer(ids[0], isCorrect = true) }
        val later = QuizSessionViewModel(unitDeckId, ids, repository)
        waitUntil { !later.uiState.value.isLoading }
        assertEquals(setOf(3), later.uiState.value.interstitialBySlot.keys)
        assertNull(later.uiState.value.activeInterstitial)

        // The course map lists both units with their intros, starting at the current one.
        val details = runBlocking { repository.observeDeckDetails(unitDeckId).first() }
        assertEquals(listOf("Organelos", "Material genético"), details.courseMap.units.map { it.name })
        assertTrue(details.courseMap.units.all { it.intro.isNotBlank() })
        assertEquals(1, details.courseMap.currentPosition)
    }
}
