package com.example.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.QuestionType
import com.example.data.model.StudyQuestion
import com.example.data.repository.QuizRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AvailabilityFilter {
    DUE,
    ALL,
    LAPSED
}

data class DeckPrepUiState(
    val deckTitle: String = "",
    val allQuestions: List<StudyQuestion> = emptyList(),
    val visibleQuestions: List<StudyQuestion> = emptyList(),
    val availabilityFilter: AvailabilityFilter = AvailabilityFilter.ALL,
    val typeFilter: QuestionType? = null,
    val nowMillis: Long = System.currentTimeMillis(),
    val dueCount: Int = 0,
    val lapsedCount: Int = 0,
    val activeCount: Int = 0,
    val snackbarMessage: String? = null
)

class DeckPrepViewModel(
    private val deckId: Long,
    private val repository: QuizRepository
) : ViewModel() {

    private val availabilityFilter = MutableStateFlow(AvailabilityFilter.ALL)
    private val typeFilter = MutableStateFlow<QuestionType?>(null)
    private val nowMillis = MutableStateFlow(System.currentTimeMillis())
    private val snackbarMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<DeckPrepUiState> = combine(
        repository.observeDeck(deckId),
        repository.observeQuestionsForDeck(deckId),
        combine(availabilityFilter, typeFilter, nowMillis, snackbarMessage) { avail, type, now, msg ->
            FilterParams(avail, type, now, msg)
        }
    ) { deck, questions, params ->
        val dueQuestions = questions.filter { it.isDue(params.now) }
        val lapsedQuestions = questions.filter { it.needsReinforcement() }

        val filteredByAvailability = when (params.availability) {
            AvailabilityFilter.DUE -> dueQuestions
            AvailabilityFilter.ALL -> questions
            AvailabilityFilter.LAPSED -> lapsedQuestions
        }
        val filtered = if (params.type == null) {
            filteredByAvailability
        } else {
            filteredByAvailability.filter { it.type == params.type }
        }

        DeckPrepUiState(
            deckTitle = deck?.title.orEmpty(),
            allQuestions = questions,
            visibleQuestions = filtered,
            availabilityFilter = params.availability,
            typeFilter = params.type,
            nowMillis = params.now,
            dueCount = dueQuestions.size,
            lapsedCount = lapsedQuestions.size,
            activeCount = questions.count { it.isIncluded },
            snackbarMessage = params.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DeckPrepUiState()
    )

    fun refreshNow() {
        nowMillis.value = System.currentTimeMillis()
    }

    fun setAvailabilityFilter(filter: AvailabilityFilter) {
        availabilityFilter.value = filter
    }

    fun setTypeFilter(type: QuestionType?) {
        typeFilter.value = type
    }

    fun toggleQuestionIncluded(question: StudyQuestion) {
        viewModelScope.launch {
            repository.setQuestionIncluded(question.id, !question.isIncluded)
        }
    }

    fun setVisibleIncluded(included: Boolean) {
        val visibleIds = uiState.value.visibleQuestions.map { it.id }
        viewModelScope.launch {
            repository.setQuestionsIncluded(visibleIds, included)
        }
    }

    fun resetCooldowns() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            repository.resetDeckCooldowns(deckId, now)
            nowMillis.value = now
            snackbarMessage.value = "Todas las preguntas están listas para practicar"
        }
    }

    fun consumeSnackbar() {
        snackbarMessage.value = null
    }

    private data class FilterParams(
        val availability: AvailabilityFilter,
        val type: QuestionType?,
        val now: Long,
        val snackbarMessage: String?
    )
}
