package io.github.yeiner00.testudio.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.yeiner00.testudio.data.repository.DeckDetails
import io.github.yeiner00.testudio.data.repository.QuizRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class DeckDetailsViewModel(
    deckId: Long,
    repository: QuizRepository
) : ViewModel() {

    val uiState: StateFlow<DeckDetails> = repository.observeDeckDetails(deckId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DeckDetails(
                deckTitle = "",
                deckDescription = "",
                attemptCount = 0,
                averagePercent = null,
                mostFailedQuestions = emptyList()
            )
        )
}
