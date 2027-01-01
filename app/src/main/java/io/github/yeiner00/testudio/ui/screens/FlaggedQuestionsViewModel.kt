package io.github.yeiner00.testudio.ui.screens

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.yeiner00.testudio.data.model.QuestionType
import io.github.yeiner00.testudio.data.model.StudyQuestion
import io.github.yeiner00.testudio.data.repository.QuizRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class FlaggedQuestionsUiState(
    val isLoading: Boolean = true,
    val deckTitle: String = "",
    val totalFlaggedCount: Int = 0,
    val typeFilter: QuestionType? = null,
    val visibleItems: List<StudyQuestion> = emptyList()
)

class FlaggedQuestionsViewModel(
    private val deckId: Long,
    private val repository: QuizRepository
) : ViewModel() {

    private val typeFilter = MutableStateFlow<QuestionType?>(null)

    val uiState: StateFlow<FlaggedQuestionsUiState> = combine(
        repository.observeDeck(deckId),
        repository.observeFlaggedQuestionsForDeck(deckId),
        typeFilter
    ) { deck, flaggedQuestions, qType ->
        val visible = if (qType == null) {
            flaggedQuestions
        } else {
            flaggedQuestions.filter { it.type == qType }
        }

        FlaggedQuestionsUiState(
            isLoading = false,
            deckTitle = deck?.title.orEmpty(),
            totalFlaggedCount = flaggedQuestions.size,
            typeFilter = qType,
            visibleItems = visible
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = FlaggedQuestionsUiState()
        )

    fun setTypeFilter(type: QuestionType?) {
        typeFilter.value = type
    }

    fun unflagQuestion(questionId: Long) {
        viewModelScope.launch {
            repository.setQuestionFlagged(questionId, flagged = false)
        }
    }

    fun launchPayloadForVisible(): Pair<Long, List<Long>>? {
        val visible = uiState.value.visibleItems
        if (visible.isEmpty()) return null
        return deckId to visible.map { it.id }
    }
}
