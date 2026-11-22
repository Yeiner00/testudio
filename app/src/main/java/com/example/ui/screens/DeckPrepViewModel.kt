package com.example.ui.screens

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.QuestionType
import com.example.data.model.StudyQuestion
import com.example.data.repository.QuizRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AvailabilityFilter {
    DUE,
    ALL,
    LAPSED,
    FLAGGED
}

@Immutable
data class DeckPrepUiState(
    val deckTitle: String = "",
    val totalCount: Int = 0,
    val visibleQuestions: List<StudyQuestion> = emptyList(),
    val hasMoreQuestions: Boolean = false,
    val availabilityFilter: AvailabilityFilter = AvailabilityFilter.ALL,
    val typeFilter: QuestionType? = null,
    val nowMillis: Long = System.currentTimeMillis(),
    val dueCount: Int = 0,
    val lapsedCount: Int = 0,
    val flaggedCount: Int = 0,
    val activeCount: Int = 0,
    val filteredCount: Int = 0,
    val filteredActiveCount: Int = 0,
    val snackbarMessage: String? = null
) {
    val areAllFilteredSelected: Boolean
        get() = filteredCount > 0 && filteredActiveCount == filteredCount
}

class DeckPrepViewModel(
    private val deckId: Long,
    private val repository: QuizRepository
) : ViewModel() {

    companion object {
        const val QUESTION_PAGE_SIZE = 25
    }

    private val availabilityFilter = MutableStateFlow(AvailabilityFilter.ALL)
    private val typeFilter = MutableStateFlow<QuestionType?>(null)
    private val nowMillis = MutableStateFlow(System.currentTimeMillis())
    private val visibleLimit = MutableStateFlow(QUESTION_PAGE_SIZE)
    private val snackbarMessage = MutableStateFlow<String?>(null)

    @Volatile
    private var latestFilteredIds: List<Long> = emptyList()

    val uiState: StateFlow<DeckPrepUiState> = combine(
        repository.observeDeck(deckId),
        repository.observeQuestionsForDeck(deckId),
        combine(availabilityFilter, typeFilter, nowMillis, visibleLimit, snackbarMessage) { avail, type, now, limit, msg ->
            FilterParams(avail, type, now, limit, msg)
        }
    ) { deck, questions, params ->
        val dueQuestions = questions.filter { it.isDue(params.now) }
        val lapsedQuestions = questions.filter { it.needsReinforcement() }
        val flaggedQuestions = questions.filter { it.isFlagged }

        val filteredByAvailability = when (params.availability) {
            AvailabilityFilter.DUE -> dueQuestions
            AvailabilityFilter.ALL -> questions
            AvailabilityFilter.LAPSED -> lapsedQuestions
            AvailabilityFilter.FLAGGED -> flaggedQuestions
        }
        val filtered = if (params.type == null) {
            filteredByAvailability
        } else {
            filteredByAvailability.filter { it.type == params.type }
        }
        latestFilteredIds = filtered.map { it.id }

        DeckPrepUiState(
            deckTitle = deck?.title.orEmpty(),
            totalCount = questions.size,
            visibleQuestions = filtered.take(params.limit),
            hasMoreQuestions = filtered.size > params.limit,
            availabilityFilter = params.availability,
            typeFilter = params.type,
            nowMillis = params.now,
            dueCount = dueQuestions.size,
            lapsedCount = lapsedQuestions.size,
            flaggedCount = flaggedQuestions.size,
            activeCount = questions.count { it.isIncluded },
            filteredCount = filtered.size,
            filteredActiveCount = filtered.count { it.isIncluded },
            snackbarMessage = params.snackbarMessage
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DeckPrepUiState()
        )

    fun refreshNow() {
        nowMillis.value = System.currentTimeMillis()
    }

    fun loadMoreQuestions() {
        if (uiState.value.hasMoreQuestions) {
            visibleLimit.value += QUESTION_PAGE_SIZE
        }
    }

    fun setAvailabilityFilter(filter: AvailabilityFilter) {
        availabilityFilter.value = filter
        visibleLimit.value = QUESTION_PAGE_SIZE
    }

    fun setTypeFilter(type: QuestionType?) {
        typeFilter.value = type
        visibleLimit.value = QUESTION_PAGE_SIZE
    }

    fun toggleQuestionIncluded(question: StudyQuestion) {
        viewModelScope.launch {
            repository.setQuestionIncluded(question.id, !question.isIncluded)
        }
    }

    fun toggleQuestionFlagged(question: StudyQuestion) {
        viewModelScope.launch {
            repository.setQuestionFlagged(question.id, !question.isFlagged)
        }
    }

    fun toggleFilteredIncluded() {
        val selectAll = !uiState.value.areAllFilteredSelected
        setVisibleIncluded(selectAll)
    }

    fun setVisibleIncluded(included: Boolean) {
        val visibleIds = latestFilteredIds
        if (visibleIds.isEmpty()) return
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
        val limit: Int,
        val snackbarMessage: String?
    )
}
