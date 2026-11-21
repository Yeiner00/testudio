package com.example.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.EvaluationResult
import com.example.data.model.QuestionPayload
import com.example.data.model.QuestionType
import com.example.data.model.StudyQuestion
import com.example.data.model.UserAnswer
import com.example.data.repository.QuizRepository
import com.example.domain.QuizEvaluator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AnsweredRecord(
    val question: StudyQuestion,
    val userAnswer: UserAnswer,
    val evaluation: EvaluationResult
)

data class QuizSessionUiState(
    val isLoading: Boolean = true,
    val deckTitle: String = "",
    val questions: List<StudyQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val shuffledRightIndicesByQuestionId: Map<Long, List<Int>> = emptyMap(),
    val currentAnswer: UserAnswer? = null,
    val currentEvaluation: EvaluationResult? = null,
    val records: List<AnsweredRecord> = emptyList(),
    val isCompleted: Boolean = false
) {
    val currentQuestion: StudyQuestion? get() = questions.getOrNull(currentIndex)
    val totalCount: Int get() = questions.size
    val correctCount: Int get() = records.count { it.evaluation.isCorrect }
    val wrongCount: Int get() = records.count { !it.evaluation.isCorrect }
    val accuracyPercent: Int
        get() = if (records.isEmpty()) 0 else (correctCount * 100) / records.size
    val missedRecords: List<AnsweredRecord>
        get() = records.filter { !it.evaluation.isCorrect }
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

    private fun startWithQuestions(title: String, loaded: List<StudyQuestion>) {
        val shuffledMap = buildMap<Long, List<Int>> {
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
        _uiState.value = QuizSessionUiState(
            isLoading = false,
            deckTitle = title,
            questions = loaded,
            currentIndex = 0,
            shuffledRightIndicesByQuestionId = shuffledMap,
            currentAnswer = null,
            currentEvaluation = null,
            records = emptyList(),
            isCompleted = loaded.isEmpty()
        )
    }

    fun selectSingleChoice(index: Int) {
        if (_uiState.value.currentEvaluation != null) return
        val answer = UserAnswer.SingleChoice(index)
        _uiState.update { it.copy(currentAnswer = answer) }
        submitCurrentAnswer(answer)
    }

    fun selectTrueFalse(value: Boolean) {
        if (_uiState.value.currentEvaluation != null) return
        val answer = UserAnswer.TrueFalse(value)
        _uiState.update { it.copy(currentAnswer = answer) }
        submitCurrentAnswer(answer)
    }

    fun toggleMultipleChoice(index: Int) {
        if (_uiState.value.currentEvaluation != null) return
        _uiState.update { state ->
            val currentSet = (state.currentAnswer as? UserAnswer.MultipleChoice)?.selectedIndices ?: emptySet()
            val updated = if (index in currentSet) currentSet - index else currentSet + index
            state.copy(currentAnswer = UserAnswer.MultipleChoice(updated))
        }
    }

    fun updateMatchingPair(leftIndex: Int, rightOriginalIndex: Int?) {
        if (_uiState.value.currentEvaluation != null) return
        _uiState.update { state ->
            val currentMap = (state.currentAnswer as? UserAnswer.Matching)?.leftToRightIndex.orEmpty().toMutableMap()
            if (rightOriginalIndex == null) {
                currentMap.remove(leftIndex)
            } else {
                val existingLeft = currentMap.entries.firstOrNull { it.value == rightOriginalIndex }?.key
                if (existingLeft != null) {
                    currentMap.remove(existingLeft)
                }
                currentMap[leftIndex] = rightOriginalIndex
            }
            state.copy(currentAnswer = UserAnswer.Matching(currentMap))
        }
    }

    fun submitAnswer() {
        val state = _uiState.value
        val answer = state.currentAnswer ?: return
        if (state.currentEvaluation != null) return
        submitCurrentAnswer(answer)
    }

    private fun submitCurrentAnswer(answer: UserAnswer) {
        val state = _uiState.value
        val question = state.currentQuestion ?: return
        val evaluation = QuizEvaluator.evaluate(question, answer)

        _uiState.update {
            it.copy(
                currentEvaluation = evaluation,
                records = it.records + AnsweredRecord(question, answer, evaluation)
            )
        }

        viewModelScope.launch {
            repository.recordAnswer(question.id, evaluation.isCorrect)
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
                        correctCount = state.records.count { it.evaluation.isCorrect }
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
        if (state.currentEvaluation != null) return false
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
