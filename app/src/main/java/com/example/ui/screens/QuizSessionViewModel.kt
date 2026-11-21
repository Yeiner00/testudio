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
    val shuffledRightIndicesByQuestionId: Map<Long, List<Int>> = emptyMap(),
    val currentAnswer: UserAnswer? = null,
    val currentEvaluation: EvaluationResult? = null,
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
}

class QuizSessionViewModel(
    private val deckId: Long,
    private val initialQuestionIds: List<Long>,
    private val repository: QuizRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizSessionUiState())
    val uiState: StateFlow<QuizSessionUiState> = _uiState.asStateFlow()

    init {
        loadSession()
    }

    private fun loadSession() {
        viewModelScope.launch {
            val title = repository.getDeckTitle(deckId)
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
        _uiState.value = QuizSessionUiState(
            isLoading = false,
            deckTitle = title,
            questions = loaded,
            currentIndex = 0,
            shuffledRightIndicesByQuestionId = shuffledMap,
            currentAnswer = null,
            currentEvaluation = null,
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
        if (state.currentEvaluation != null || state.isSubmitting) return
        _uiState.update { it.copy(currentAnswer = UserAnswer.SingleChoice(index)) }
    }

    fun selectTrueFalse(value: Boolean) {
        val state = _uiState.value
        if (state.currentEvaluation != null || state.isSubmitting) return
        _uiState.update { it.copy(currentAnswer = UserAnswer.TrueFalse(value)) }
    }

    fun toggleMultipleChoice(index: Int) {
        val state = _uiState.value
        if (state.currentEvaluation != null || state.isSubmitting) return
        _uiState.update { current ->
            val currentSet = (current.currentAnswer as? UserAnswer.MultipleChoice)?.selectedIndices ?: emptySet()
            val updated = if (index in currentSet) currentSet - index else currentSet + index
            current.copy(currentAnswer = UserAnswer.MultipleChoice(updated))
        }
    }

    fun updateMatchingPair(leftIndex: Int, rightOriginalIndex: Int?) {
        val state = _uiState.value
        if (state.currentEvaluation != null || state.isSubmitting) return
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

    fun revealAnswer() {
        evaluateAndHandle(advanceImmediately = false)
    }

    fun continueWithoutFeedback() {
        evaluateAndHandle(advanceImmediately = true)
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
                if (current.currentEvaluation != null || current.currentQuestion?.id != question.id) {
                    return@update current.copy(isSubmitting = false)
                }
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
                    current.copy(
                        currentIndex = if (completed) current.currentIndex else nextIdx,
                        currentAnswer = null,
                        currentEvaluation = null,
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

    fun nextQuestion() {
        val state = _uiState.value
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
            _uiState.update {
                it.copy(
                    currentIndex = nextIdx,
                    currentAnswer = null,
                    currentEvaluation = null
                )
            }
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
        if (state.currentEvaluation != null || state.isSubmitting) return false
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
