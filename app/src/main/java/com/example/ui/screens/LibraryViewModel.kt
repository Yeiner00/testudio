package com.example.ui.screens

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.DeckWithStats
import com.example.data.model.DeckLaunchResult
import com.example.data.repository.QuizRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class LibraryUiState(
    val isLoading: Boolean = true,
    val decks: List<DeckWithStats> = emptyList(),
    val hasMoreDecks: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isImporting: Boolean = false,
    val importError: String? = null,
    val snackbarMessage: String? = null,
    val pendingCooldownLaunch: DeckLaunchResult.InCooldown? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModel(
    private val repository: QuizRepository
) : ViewModel() {

    companion object {
        const val DECK_PAGE_SIZE = 15
    }

    private val refreshTick = MutableStateFlow(System.currentTimeMillis())
    private val loadedDeckLimit = MutableStateFlow(DECK_PAGE_SIZE)
    private val isLoadingMore = MutableStateFlow(false)
    private val isImporting = MutableStateFlow(false)
    private val importError = MutableStateFlow<String?>(null)
    private val snackbarMessage = MutableStateFlow<String?>(null)
    private val pendingCooldownLaunch = MutableStateFlow<DeckLaunchResult.InCooldown?>(null)

    private val seededSignal = repository.isSeeded
        .filter { it }
        .distinctUntilChanged()

    private val pagedDecksFlow = combine(seededSignal, refreshTick, loadedDeckLimit) { _, now, limit ->
        now to limit
    }.flatMapLatest { (now, limit) ->
        repository.observeDecksWithStatsPaged(nowMillis = now, limit = limit)
    }

    private val decksCountFlow = seededSignal.flatMapLatest {
        repository.observeDecksCount()
    }

    private val decksMetaFlow = combine(
        pagedDecksFlow,
        decksCountFlow,
        isLoadingMore
    ) { decks, totalCount, loadingMore ->
        if (loadingMore) {
            isLoadingMore.value = false
        }
        DecksSnapshot(
            decks = decks,
            hasMoreDecks = decks.size < totalCount,
            isLoadingMore = loadingMore && decks.size < totalCount
        )
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        decksMetaFlow,
        isImporting,
        importError,
        snackbarMessage,
        pendingCooldownLaunch
    ) { snapshot, importing, error, message, cooldown ->
        LibraryUiState(
            isLoading = false,
            decks = snapshot.decks,
            hasMoreDecks = snapshot.hasMoreDecks,
            isLoadingMore = snapshot.isLoadingMore,
            isImporting = importing,
            importError = error,
            snackbarMessage = message,
            pendingCooldownLaunch = cooldown
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = LibraryUiState()
        )

    fun refreshNow() {
        refreshTick.value = System.currentTimeMillis()
    }

    fun loadMoreDecks() {
        val current = uiState.value
        if (!current.hasMoreDecks || isLoadingMore.value) return
        isLoadingMore.value = true
        loadedDeckLimit.value += DECK_PAGE_SIZE
    }

    private data class DecksSnapshot(
        val decks: List<DeckWithStats>,
        val hasMoreDecks: Boolean,
        val isLoadingMore: Boolean
    )

    fun clearImportError() {
        importError.value = null
    }

    fun consumeSnackbar() {
        snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        snackbarMessage.value = message
    }

    fun dismissCooldownDialog() {
        pendingCooldownLaunch.value = null
    }

    fun onDeckCardClicked(
        deckId: Long,
        noActiveMessage: String,
        onLaunchQuiz: (deckId: Long, questionIds: List<Long>) -> Unit
    ) {
        viewModelScope.launch {
            when (val result = repository.prepareDeckLaunch(deckId)) {
                is DeckLaunchResult.Ready -> {
                    onLaunchQuiz(deckId, result.questionIds)
                }
                is DeckLaunchResult.InCooldown -> {
                    pendingCooldownLaunch.value = result
                }
                DeckLaunchResult.NoActiveQuestions -> {
                    snackbarMessage.value = noActiveMessage
                }
            }
        }
    }

    fun importJson(rawJson: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            isImporting.value = true
            importError.value = null
            val result = repository.importDeckFromJson(rawJson)
            isImporting.value = false
            result.fold(
                onSuccess = { (_, count) ->
                    refreshNow()
                    snackbarMessage.value = "Mazo importado con $count preguntas"
                    onSuccess()
                },
                onFailure = { error ->
                    importError.value = error.message ?: "Formato JSON no válido."
                }
            )
        }
    }

    fun updateDeckQuestionLimit(deckId: Long, limit: Int) {
        viewModelScope.launch {
            repository.updateDeckQuestionLimit(deckId, limit)
            refreshNow()
        }
    }

    fun deleteDeck(deckId: Long) {
        viewModelScope.launch {
            repository.deleteDeck(deckId)
            refreshNow()
        }
    }
}
