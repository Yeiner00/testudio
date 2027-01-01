package io.github.yeiner00.testudio.ui.screens

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.yeiner00.testudio.data.model.EvaluationResult
import io.github.yeiner00.testudio.data.model.QuestionPayload
import io.github.yeiner00.testudio.data.model.QuestionType
import io.github.yeiner00.testudio.data.model.StudyQuestion
import io.github.yeiner00.testudio.data.model.UserAnswer
import io.github.yeiner00.testudio.data.repository.QuizRepository
import io.github.yeiner00.testudio.domain.QuizEvaluator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class AnsweredRecord(
    val question: StudyQuestion,
    val userAnswer: UserAnswer,
    val evaluation: EvaluationResult,
    val revealed: Boolean = true,
    /** Session position this answer belongs to: a retried question is answered in two slots. */
    val slotIndex: Int = 0
)

/** A screen shown before a session slot instead of jumping straight to its question. */
sealed interface SessionInterstitial {
    /** First question of a unit the user has never practiced: its introduction comes first. */
    data class UnitIntro(val unit: String, val intro: String) : SessionInterstitial

    /** Start of the end-of-session round that asks the missed questions again. */
    data class RetryRound(val questionCount: Int) : SessionInterstitial
}

@Immutable
data class QuizSessionUiState(
    val isLoading: Boolean = true,
    val deckTitle: String = "",
    /**
     * Session slots in order. The first [firstPassCount] are the session's questions; after
     * them come the missed ones again (the retry round), so a question id can appear twice.
     */
    val questions: List<StudyQuestion> = emptyList(),
    val firstPassCount: Int = 0,
    val currentIndex: Int = 0,
    val highestVisitedIndex: Int = 0,
    val shuffledRightIndicesByQuestionId: Map<Long, List<Int>> = emptyMap(),
    /**
     * Display order of choice options per slot (original option indices), shuffled each
     * session, and again for a retry, so the right answer cannot be remembered by its position.
     */
    val optionOrderBySlot: Map<Int, List<Int>> = emptyMap(),
    val interstitialBySlot: Map<Int, SessionInterstitial> = emptyMap(),
    val dismissedInterstitialSlots: Set<Int> = emptySet(),
    /** Introduction text per unit name, for the units of this deck that have one. */
    val unitIntros: Map<String, String> = emptyMap(),
    val currentAnswer: UserAnswer? = null,
    val currentEvaluation: EvaluationResult? = null,
    val isReviewingAnswered: Boolean = false,
    val isSubmitting: Boolean = false,
    /** Every answer of the session, retries included. */
    val records: List<AnsweredRecord> = emptyList(),
    /** First-attempt results only: the retry round never changes the grade. */
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val accuracyPercent: Int = 0,
    /** Questions missed on their first attempt. */
    val missedRecords: List<AnsweredRecord> = emptyList(),
    val isCompleted: Boolean = false
) {
    val currentQuestion: StudyQuestion? get() = questions.getOrNull(currentIndex)
    val totalCount: Int get() = questions.size
    val canGoPrevious: Boolean get() = currentIndex > 0
    val canGoForward: Boolean get() = currentIndex < highestVisitedIndex
    val firstPassAnsweredCount: Int get() = correctCount + wrongCount
    val hasRetryRound: Boolean get() = questions.size > firstPassCount
    val isRetrySlot: Boolean get() = currentIndex >= firstPassCount

    /** Interstitial to show now: the slot has one, it was not dismissed and is not answered. */
    val activeInterstitial: SessionInterstitial?
        get() = interstitialBySlot[currentIndex]?.takeIf {
            currentIndex !in dismissedInterstitialSlots && records.none { r -> r.slotIndex == currentIndex }
        }

    /** True on the last first-pass question when moving on will start the retry round. */
    val nextStartsRetryRound: Boolean
        get() = !hasRetryRound && currentIndex == questions.size - 1 && missedRecords.isNotEmpty()

    /** Ids of missed questions answered right in the retry round. */
    val recoveredQuestionIds: Set<Long>
        get() = records.asSequence()
            .filter { it.slotIndex >= firstPassCount && it.evaluation.isCorrect }
            .map { it.question.id }
            .toSet()

    val retryAnsweredCount: Int get() = records.count { it.slotIndex >= firstPassCount }

    fun recordForSlot(slotIndex: Int): AnsweredRecord? = records.lastOrNull { it.slotIndex == slotIndex }
}

class QuizSessionViewModel(
    private val deckId: Long,
    private val initialQuestionIds: List<Long>,
    private val repository: QuizRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizSessionUiState())
    val uiState: StateFlow<QuizSessionUiState> = _uiState.asStateFlow()
    private val draftAnswersBySlot = mutableMapOf<Int, UserAnswer>()

    init {
        loadSession()
    }

    private fun loadSession() {
        viewModelScope.launch {
            val title = if (deckId > 0L) repository.getDeckTitle(deckId) else ""
            val loaded = repository.getQuestionsByIds(initialQuestionIds)
            startWithQuestions(title, loaded)
        }
    }

    private suspend fun startWithQuestions(title: String, loaded: List<StudyQuestion>) {
        // Read before this session records anything: a unit counts as new only if none of its
        // questions has ever been answered.
        val unitIntros = if (deckId > 0L) repository.getUnitIntros(deckId) else emptyMap()
        val startedUnits = if (unitIntros.isEmpty()) emptySet() else repository.getStartedUnits(deckId)
        val shuffledMap = withContext(Dispatchers.Default) {
            buildMap<Long, List<Int>> {
                loaded.forEach { q ->
                    if (q.payload is QuestionPayload.Matching) {
                        val indices = q.payload.pairs.indices.toList()
                        val shuffled = if (indices.size > 1) {
                            var candidate = indices.shuffled()
                            if (candidate == indices) {
                                candidate = indices.drop(1) + indices.first()
                            }
                            candidate
                        } else indices
                        put(q.id, shuffled)
                    }
                }
            }
        }
        val optionOrderMap = withContext(Dispatchers.Default) { shuffledOptionOrders(loaded, firstSlot = 0) }
        val introSlots = buildMap<Int, SessionInterstitial> {
            val unitsInSession = mutableSetOf<String>()
            loaded.forEachIndexed { slot, q ->
                val unit = q.unit.trim()
                if (unit.isEmpty() || unit in startedUnits || !unitsInSession.add(unit)) return@forEachIndexed
                unitIntros[unit]?.takeIf { it.isNotBlank() }?.let { put(slot, SessionInterstitial.UnitIntro(unit, it)) }
            }
        }
        draftAnswersBySlot.clear()
        _uiState.value = QuizSessionUiState(
            isLoading = false,
            deckTitle = title,
            questions = loaded,
            firstPassCount = loaded.size,
            shuffledRightIndicesByQuestionId = shuffledMap,
            optionOrderBySlot = optionOrderMap,
            interstitialBySlot = introSlots,
            unitIntros = unitIntros,
            isCompleted = loaded.isEmpty()
        )
    }

    /** A fresh random option order for every choice question in [questions], keyed by slot. */
    private fun shuffledOptionOrders(questions: List<StudyQuestion>, firstSlot: Int): Map<Int, List<Int>> =
        buildMap {
            questions.forEachIndexed { offset, q ->
                val optionCount = when (val payload = q.payload) {
                    is QuestionPayload.SingleChoice -> payload.options.size
                    is QuestionPayload.MultipleChoice -> payload.options.size
                    else -> 0
                }
                if (optionCount > 1) put(firstSlot + offset, (0 until optionCount).shuffled())
            }
        }

    /**
     * Appends the retry round: each question missed on its first attempt is asked once more,
     * in a new order and with its options shuffled again. Retrieving an answer a few minutes
     * after being corrected is what fixes it; asking only once keeps a bad session short.
     */
    private fun QuizSessionUiState.withRetryRound(): QuizSessionUiState {
        val missedIds = missedRecords.map { it.question.id }.distinct()
        // Take the questions from the slots, which carry the latest flag state.
        val retryQuestions = missedIds.mapNotNull { id -> questions.firstOrNull { it.id == id } }.shuffled()
        if (retryQuestions.isEmpty()) return this
        val firstRetrySlot = questions.size
        return copy(
            questions = questions + retryQuestions,
            optionOrderBySlot = optionOrderBySlot + shuffledOptionOrders(retryQuestions, firstRetrySlot),
            interstitialBySlot = interstitialBySlot +
                (firstRetrySlot to SessionInterstitial.RetryRound(retryQuestions.size))
        )
    }

    /** Hides the current interstitial and shows the question of its slot. */
    fun dismissInterstitial() {
        _uiState.update { current ->
            if (current.activeInterstitial == null) current
            else current.copy(dismissedInterstitialSlots = current.dismissedInterstitialSlots + current.currentIndex)
        }
    }

    private fun canEditCurrent(state: QuizSessionUiState): Boolean =
        !state.isReviewingAnswered && state.currentEvaluation == null && !state.isSubmitting &&
            state.activeInterstitial == null

    fun selectSingleChoice(index: Int) {
        if (!canEditCurrent(_uiState.value)) return
        _uiState.update { it.copy(currentAnswer = UserAnswer.SingleChoice(index)) }
    }

    fun selectTrueFalse(value: Boolean) {
        if (!canEditCurrent(_uiState.value)) return
        _uiState.update { it.copy(currentAnswer = UserAnswer.TrueFalse(value)) }
    }

    fun toggleMultipleChoice(index: Int) {
        if (!canEditCurrent(_uiState.value)) return
        _uiState.update { current ->
            val currentSet = (current.currentAnswer as? UserAnswer.MultipleChoice)?.selectedIndices ?: emptySet()
            val updated = if (index in currentSet) currentSet - index else currentSet + index
            current.copy(currentAnswer = UserAnswer.MultipleChoice(updated))
        }
    }

    fun updateMatchingPair(leftIndex: Int, rightOriginalIndex: Int?) {
        if (!canEditCurrent(_uiState.value)) return
        _uiState.update { current ->
            val currentMap = (current.currentAnswer as? UserAnswer.Matching)?.leftToRightIndex.orEmpty().toMutableMap()
            if (rightOriginalIndex == null) {
                currentMap.remove(leftIndex)
            } else {
                val existingLeft = currentMap.entries.firstOrNull { it.value == rightOriginalIndex }?.key
                if (existingLeft != null) {
                    currentMap.remove(existingLeft)
                }
                currentMap[leftIndex] = rightOriginalIndex
            }
            current.copy(currentAnswer = UserAnswer.Matching(currentMap))
        }
    }

    fun toggleFlagCurrent() {
        val state = _uiState.value
        val question = state.currentQuestion ?: return
        val newFlagged = !question.isFlagged
        _uiState.update { current ->
            val updatedQuestions = current.questions.map { q ->
                if (q.id == question.id) q.copy(isFlagged = newFlagged) else q
            }
            val updatedRecords = current.records.map { record ->
                if (record.question.id == question.id) {
                    record.copy(question = record.question.copy(isFlagged = newFlagged))
                } else record
            }
            val updatedMissed = current.missedRecords.map { record ->
                if (record.question.id == question.id) {
                    record.copy(question = record.question.copy(isFlagged = newFlagged))
                } else record
            }
            current.copy(
                questions = updatedQuestions,
                records = updatedRecords,
                missedRecords = updatedMissed
            )
        }
        viewModelScope.launch {
            repository.setQuestionFlagged(question.id, newFlagged)
        }
    }

    fun revealAnswer() {
        evaluateAndHandle(advanceImmediately = false)
    }

    fun continueWithoutFeedback() {
        evaluateAndHandle(advanceImmediately = true)
    }

    /**
     * The user does not know the answer: it counts as a miss (so the question comes back soon)
     * and the correct answer plus its explanation are shown right away, so they can learn it.
     */
    fun markDontKnow() {
        val state = _uiState.value
        if (state.currentQuestion == null || !canEditCurrent(state)) return
        _uiState.update { it.copy(currentAnswer = UserAnswer.DontKnow) }
        evaluateAndHandle(advanceImmediately = false)
    }

    /**
     * Shows the answer of a question that was submitted with "Continuar" (without feedback),
     * when the user navigates back to it. The result itself does not change.
     */
    fun revealReviewedAnswer() {
        val state = _uiState.value
        val slot = state.currentIndex
        if (!state.isReviewingAnswered || state.currentEvaluation != null || state.isSubmitting) return
        val record = state.recordForSlot(slot) ?: return
        _uiState.update { current ->
            current.copy(
                currentEvaluation = record.evaluation,
                records = current.records.map { if (it === record) it.copy(revealed = true) else it },
                missedRecords = current.missedRecords.map {
                    if (it.slotIndex == slot) it.copy(revealed = true) else it
                }
            )
        }
    }

    private fun evaluateAndHandle(advanceImmediately: Boolean) {
        if (!canSubmitCurrent()) return
        val state = _uiState.value
        val question = state.currentQuestion ?: return
        val answer = state.currentAnswer ?: return
        val slot = state.currentIndex
        val isRetry = state.isRetrySlot

        _uiState.update { it.copy(isSubmitting = true) }

        viewModelScope.launch {
            val evaluation = withContext(Dispatchers.Default) {
                QuizEvaluator.evaluate(question, answer)
            }
            var sessionSummaryToSave: Pair<Int, Int>? = null

            _uiState.update { current ->
                if (current.isReviewingAnswered || current.currentEvaluation != null || current.currentIndex != slot) {
                    return@update current.copy(isSubmitting = false)
                }
                draftAnswersBySlot.remove(slot)
                val newRecord = AnsweredRecord(
                    question = question,
                    userAnswer = answer,
                    evaluation = evaluation,
                    revealed = !advanceImmediately,
                    slotIndex = slot
                )
                val countsForGrade = !isRetry
                val updatedCorrect = current.correctCount + if (countsForGrade && evaluation.isCorrect) 1 else 0
                val updatedWrong = current.wrongCount + if (countsForGrade && !evaluation.isCorrect) 1 else 0
                val answered = updatedCorrect + updatedWrong
                val answeredState = current.copy(
                    records = current.records + newRecord,
                    correctCount = updatedCorrect,
                    wrongCount = updatedWrong,
                    accuracyPercent = if (answered == 0) 0 else (updatedCorrect * 100) / answered,
                    missedRecords = if (countsForGrade && !evaluation.isCorrect) {
                        current.missedRecords + newRecord
                    } else {
                        current.missedRecords
                    },
                    isSubmitting = false
                )

                if (advanceImmediately) {
                    val (moved, firstPassDone) = answeredState.moveToNextSlot()
                    if (firstPassDone) sessionSummaryToSave = answered to updatedCorrect
                    moved
                } else {
                    answeredState.copy(
                        currentEvaluation = evaluation,
                        isReviewingAnswered = true
                    )
                }
            }

            // The retry round is practice right after a correction: it proves little about
            // memory, so it leaves the question's schedule and statistics as the miss set them.
            if (!isRetry) repository.recordAnswer(question.id, evaluation.isCorrect)
            sessionSummaryToSave?.let { (total, correct) -> saveSession(total, correct) }
        }
    }

    /**
     * Moves past the current slot: to the next one, into the retry round when the first pass
     * ends with misses, or to the summary. The second value is true when this move ends the
     * first pass, which is when the session result is saved.
     */
    private fun QuizSessionUiState.moveToNextSlot(): Pair<QuizSessionUiState, Boolean> {
        val base = if (nextStartsRetryRound) withRetryRound() else this
        val nextIdx = currentIndex + 1
        val firstPassDone = !hasRetryRound && nextIdx >= firstPassCount
        if (nextIdx >= base.questions.size) {
            return base.copy(
                currentAnswer = null,
                currentEvaluation = null,
                isReviewingAnswered = false,
                isCompleted = true
            ) to firstPassDone
        }
        val existingRecord = base.recordForSlot(nextIdx)
        return base.copy(
            currentIndex = nextIdx,
            highestVisitedIndex = maxOf(base.highestVisitedIndex, nextIdx),
            currentAnswer = existingRecord?.userAnswer ?: draftAnswersBySlot[nextIdx],
            currentEvaluation = existingRecord?.takeIf { it.revealed }?.evaluation,
            isReviewingAnswered = existingRecord != null
        ) to firstPassDone
    }

    private fun saveSession(total: Int, correct: Int) {
        if (total <= 0) return
        viewModelScope.launch {
            repository.saveStudySession(
                deckId = deckId,
                totalQuestions = total,
                correctCount = correct
            )
        }
    }

    fun previousQuestion() {
        val state = _uiState.value
        if (state.isSubmitting || state.currentIndex <= 0) return
        saveDraftOfCurrent(state)
        val prevIdx = state.currentIndex - 1
        val existingRecord = state.recordForSlot(prevIdx)
        _uiState.update { current ->
            current.copy(
                currentIndex = prevIdx,
                currentAnswer = existingRecord?.userAnswer ?: draftAnswersBySlot[prevIdx],
                currentEvaluation = existingRecord?.takeIf { it.revealed }?.evaluation,
                isReviewingAnswered = existingRecord != null
            )
        }
    }

    private fun saveDraftOfCurrent(state: QuizSessionUiState) {
        if (state.currentQuestion == null || state.isReviewingAnswered || state.currentEvaluation != null) return
        val draft = state.currentAnswer
        if (draft != null) {
            draftAnswersBySlot[state.currentIndex] = draft
        } else {
            draftAnswersBySlot.remove(state.currentIndex)
        }
    }

    fun nextQuestion() {
        val state = _uiState.value
        // Only from an answered question: a second quick tap would skip the next one unanswered.
        if (state.isSubmitting || !state.isReviewingAnswered) return
        val (moved, firstPassDone) = state.moveToNextSlot()
        _uiState.value = moved
        if (firstPassDone) saveSession(state.firstPassAnsweredCount, state.correctCount)
    }

    fun forwardQuestion() {
        val state = _uiState.value
        if (state.isSubmitting || !state.canGoForward) return
        saveDraftOfCurrent(state)
        val nextIdx = state.currentIndex + 1
        val existingRecord = state.recordForSlot(nextIdx)
        _uiState.update { current ->
            current.copy(
                currentIndex = nextIdx,
                currentAnswer = existingRecord?.userAnswer ?: draftAnswersBySlot[nextIdx],
                currentEvaluation = existingRecord?.takeIf { it.revealed }?.evaluation,
                isReviewingAnswered = existingRecord != null
            )
        }
    }

    fun repeatQuiz() {
        val title = _uiState.value.deckTitle
        viewModelScope.launch {
            val freshQuestions = repository.getQuestionsByIds(initialQuestionIds)
            if (freshQuestions.isNotEmpty()) {
                startWithQuestions(title, freshQuestions)
            }
        }
    }

    fun canSubmitCurrent(): Boolean {
        val state = _uiState.value
        val question = state.currentQuestion ?: return false
        if (!canEditCurrent(state)) return false
        if (state.currentAnswer is UserAnswer.DontKnow) return true
        return when (question.type) {
            QuestionType.MULTIPLE_CHOICE -> {
                val chosen = (state.currentAnswer as? UserAnswer.MultipleChoice)?.selectedIndices
                !chosen.isNullOrEmpty()
            }
            QuestionType.MATCHING -> {
                val pairCount = (question.payload as? QuestionPayload.Matching)?.pairs?.size ?: 0
                val chosenCount = (state.currentAnswer as? UserAnswer.Matching)?.leftToRightIndex?.size ?: 0
                pairCount > 0 && chosenCount == pairCount
            }
            else -> state.currentAnswer != null
        }
    }
}
