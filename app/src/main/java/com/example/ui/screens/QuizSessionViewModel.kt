package com.example.ui.screens

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.EvaluationResult
import com.example.data.model.QuestionPayload
import com.example.data.model.QuestionType
import com.example.data.model.StudyQuestion
import com.example.data.model.UserAnswer
import com.example.data.repository.QuizRepository
import com.example.domain.QuizEvaluator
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
    val revealed: Boolean = true
)

@Immutable
data class QuizSessionUiState(
    val isLoading: Boolean = true,
    val deckTitle: String = "",
    val questions: List<StudyQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val highestVisitedIndex: Int = 0,
    val shuffledRightIndicesByQuestionId: Map<Long, List<Int>> = emptyMap(),
    /**
     * Display order of choice options per question (original option indices), shuffled each
     * session so the right answer cannot be remembered by its position.
     */
    val optionOrderByQuestionId: Map<Long, List<Int>> = emptyMap(),
    val currentAnswer: UserAnswer? = null,
    val currentEvaluation: EvaluationResult? = null,
    val isReviewingAnswered: Boolean = false,
    val isSubmitting: Boolean = false,
    val records: List<AnsweredRecord> = emptyList(),
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val accuracyPercent: Int = 0,
    val missedRecords: List<AnsweredRecord> = emptyList(),
    val isCompleted: Boolean = false
) {
    val currentQuestion: StudyQuestion? get() = questions.getOrNull(currentIndex)
    val totalCount: Int get() = questions.size
    val canGoPrevious: Boolean get() = currentIndex > 0
    val canGoForward: Boolean get() = currentIndex < highestVisitedIndex
}

class QuizSessionViewModel(
    private val deckId: Long,
    private val initialQuestionIds: List<Long>,
    private val repository: QuizRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizSessionUiState())
    val uiState: StateFlow<QuizSessionUiState> = _uiState.asStateFlow()
    private val draftAnswersByQuestionId = mutableMapOf<Long, UserAnswer>()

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
        val optionOrderMap = withContext(Dispatchers.Default) {
            buildMap<Long, List<Int>> {
                loaded.forEach { q ->
                    val optionCount = when (val payload = q.payload) {
                        is QuestionPayload.SingleChoice -> payload.options.size
                        is QuestionPayload.MultipleChoice -> payload.options.size
                        else -> 0
                    }
                    if (optionCount > 1) put(q.id, (0 until optionCount).shuffled())
                }
            }
        }
        draftAnswersByQuestionId.clear()
        _uiState.value = QuizSessionUiState(
            isLoading = false,
            deckTitle = title,
            questions = loaded,
            currentIndex = 0,
            highestVisitedIndex = 0,
            shuffledRightIndicesByQuestionId = shuffledMap,
            optionOrderByQuestionId = optionOrderMap,
            currentAnswer = null,
            currentEvaluation = null,
            isReviewingAnswered = false,
            isSubmitting = false,
            records = emptyList(),
            correctCount = 0,
            wrongCount = 0,
            accuracyPercent = 0,
            missedRecords = emptyList(),
            isCompleted = loaded.isEmpty()
        )
    }

    fun selectSingleChoice(index: Int) {
        val state = _uiState.value
        if (state.isReviewingAnswered || state.currentEvaluation != null || state.isSubmitting) return
        _uiState.update { it.copy(currentAnswer = UserAnswer.SingleChoice(index)) }
    }

    fun selectTrueFalse(value: Boolean) {
        val state = _uiState.value
        if (state.isReviewingAnswered || state.currentEvaluation != null || state.isSubmitting) return
        _uiState.update { it.copy(currentAnswer = UserAnswer.TrueFalse(value)) }
    }

    fun toggleMultipleChoice(index: Int) {
        val state = _uiState.value
        if (state.isReviewingAnswered || state.currentEvaluation != null || state.isSubmitting) return
        _uiState.update { current ->
            val currentSet = (current.currentAnswer as? UserAnswer.MultipleChoice)?.selectedIndices ?: emptySet()
            val updated = if (index in currentSet) currentSet - index else currentSet + index
            current.copy(currentAnswer = UserAnswer.MultipleChoice(updated))
        }
    }

    fun updateMatchingPair(leftIndex: Int, rightOriginalIndex: Int?) {
        val state = _uiState.value
        if (state.isReviewingAnswered || state.currentEvaluation != null || state.isSubmitting) return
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
        if (state.currentQuestion == null || state.isReviewingAnswered ||
            state.currentEvaluation != null || state.isSubmitting
        ) return
        _uiState.update { it.copy(currentAnswer = UserAnswer.DontKnow) }
        evaluateAndHandle(advanceImmediately = false)
    }

    /**
     * Shows the answer of a question that was submitted with "Continuar" (without feedback),
     * when the user navigates back to it. The result itself does not change.
     */
    fun revealReviewedAnswer() {
        val state = _uiState.value
        val question = state.currentQuestion ?: return
        if (!state.isReviewingAnswered || state.currentEvaluation != null || state.isSubmitting) return
        val record = state.records.lastOrNull { it.question.id == question.id } ?: return
        _uiState.update { current ->
            current.copy(
                currentEvaluation = record.evaluation,
                records = current.records.map { if (it === record) it.copy(revealed = true) else it },
                missedRecords = current.missedRecords.map {
                    if (it.question.id == question.id) it.copy(revealed = true) else it
                }
            )
        }
    }

    private fun evaluateAndHandle(advanceImmediately: Boolean) {
        if (!canSubmitCurrent()) return
        val state = _uiState.value
        val question = state.currentQuestion ?: return
        val answer = state.currentAnswer ?: return

        _uiState.update { it.copy(isSubmitting = true) }

        viewModelScope.launch {
            val evaluation = withContext(Dispatchers.Default) {
                QuizEvaluator.evaluate(question, answer)
            }
            var sessionSummaryToSave: Pair<Int, Int>? = null

            _uiState.update { current ->
                if (current.isReviewingAnswered || current.currentEvaluation != null || current.currentQuestion?.id != question.id) {
                    return@update current.copy(isSubmitting = false)
                }
                draftAnswersByQuestionId.remove(question.id)
                val newRecord = AnsweredRecord(
                    question = question,
                    userAnswer = answer,
                    evaluation = evaluation,
                    revealed = !advanceImmediately
                )
                val updatedRecords = current.records + newRecord
                val updatedCorrect = current.correctCount + if (evaluation.isCorrect) 1 else 0
                val updatedWrong = current.wrongCount + if (evaluation.isCorrect) 0 else 1
                val updatedMissed = if (evaluation.isCorrect) {
                    current.missedRecords
                } else {
                    current.missedRecords + newRecord
                }
                val updatedAccuracy = if (updatedRecords.isEmpty()) 0 else (updatedCorrect * 100) / updatedRecords.size

                if (advanceImmediately) {
                    val nextIdx = current.currentIndex + 1
                    val completed = nextIdx >= current.questions.size
                    if (completed && updatedRecords.isNotEmpty()) {
                        sessionSummaryToSave = updatedRecords.size to updatedCorrect
                    }
                    val nextQ = if (completed) null else current.questions.getOrNull(nextIdx)
                    current.copy(
                        currentIndex = if (completed) current.currentIndex else nextIdx,
                        highestVisitedIndex = if (completed) current.highestVisitedIndex else maxOf(current.highestVisitedIndex, nextIdx),
                        currentAnswer = nextQ?.let { draftAnswersByQuestionId[it.id] },
                        currentEvaluation = null,
                        isReviewingAnswered = false,
                        isSubmitting = false,
                        records = updatedRecords,
                        correctCount = updatedCorrect,
                        wrongCount = updatedWrong,
                        accuracyPercent = updatedAccuracy,
                        missedRecords = updatedMissed,
                        isCompleted = completed
                    )
                } else {
                    current.copy(
                        currentEvaluation = evaluation,
                        isReviewingAnswered = true,
                        isSubmitting = false,
                        records = updatedRecords,
                        correctCount = updatedCorrect,
                        wrongCount = updatedWrong,
                        accuracyPercent = updatedAccuracy,
                        missedRecords = updatedMissed
                    )
                }
            }

            repository.recordAnswer(question.id, evaluation.isCorrect)
            sessionSummaryToSave?.let { (total, correct) ->
                repository.saveStudySession(
                    deckId = deckId,
                    totalQuestions = total,
                    correctCount = correct
                )
            }
        }
    }

    fun previousQuestion() {
        val state = _uiState.value
        if (state.isSubmitting || state.currentIndex <= 0) return

        val leavingQuestion = state.currentQuestion
        if (leavingQuestion != null && !state.isReviewingAnswered && state.currentEvaluation == null) {
            val draft = state.currentAnswer
            if (draft != null) {
                draftAnswersByQuestionId[leavingQuestion.id] = draft
            } else {
                draftAnswersByQuestionId.remove(leavingQuestion.id)
            }
        }

        val prevIdx = state.currentIndex - 1
        val prevQuestion = state.questions.getOrNull(prevIdx) ?: return
        val existingRecord = state.records.lastOrNull { it.question.id == prevQuestion.id }

        _uiState.update { current ->
            current.copy(
                currentIndex = prevIdx,
                currentAnswer = existingRecord?.userAnswer ?: draftAnswersByQuestionId[prevQuestion.id],
                currentEvaluation = existingRecord?.takeIf { it.revealed }?.evaluation,
                isReviewingAnswered = existingRecord != null
            )
        }
    }

    fun nextQuestion() {
        val state = _uiState.value
        if (state.isSubmitting) return
        val nextIdx = state.currentIndex + 1
        if (nextIdx >= state.questions.size) {
            _uiState.update { it.copy(isCompleted = true) }
            viewModelScope.launch {
                if (state.records.isNotEmpty()) {
                    repository.saveStudySession(
                        deckId = deckId,
                        totalQuestions = state.records.size,
                        correctCount = state.correctCount
                    )
                }
            }
        } else {
            val nextQ = state.questions.getOrNull(nextIdx) ?: return
            val existingRecord = state.records.lastOrNull { it.question.id == nextQ.id }
            _uiState.update { current ->
                current.copy(
                    currentIndex = nextIdx,
                    highestVisitedIndex = maxOf(current.highestVisitedIndex, nextIdx),
                    currentAnswer = existingRecord?.userAnswer ?: draftAnswersByQuestionId[nextQ.id],
                    currentEvaluation = existingRecord?.takeIf { it.revealed }?.evaluation,
                    isReviewingAnswered = existingRecord != null
                )
            }
        }
    }

    fun forwardQuestion() {
        val state = _uiState.value
        if (state.isSubmitting || !state.canGoForward) return
        val nextIdx = state.currentIndex + 1
        val nextQ = state.questions.getOrNull(nextIdx) ?: return
        val existingRecord = state.records.lastOrNull { it.question.id == nextQ.id }
        _uiState.update { current ->
            current.copy(
                currentIndex = nextIdx,
                currentAnswer = existingRecord?.userAnswer ?: draftAnswersByQuestionId[nextQ.id],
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
        if (state.isReviewingAnswered || state.currentEvaluation != null || state.isSubmitting) return false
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
