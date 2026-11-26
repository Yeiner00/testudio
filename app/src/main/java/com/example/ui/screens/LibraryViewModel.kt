package com.example.ui.screens

import android.content.ContentResolver
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.DeckWithStats
import com.example.data.model.DeckLaunchResult
import com.example.data.repository.ExportedDeckFile
import com.example.data.repository.QuizRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class LibraryUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val decks: List<DeckWithStats> = emptyList(),
    val totalDecksCount: Int = 0,
    val nowMillis: Long = System.currentTimeMillis(),
    val hasMoreDecks: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isImporting: Boolean = false,
    val importError: String? = null,
    val snackbarMessage: String? = null,
    val pendingCooldownLaunch: DeckLaunchResult.InCooldown? = null,
    val pendingExport: ExportedDeckFile? = null
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class LibraryViewModel(
    private val repository: QuizRepository
) : ViewModel() {

    companion object {
        const val DECK_PAGE_SIZE = 15
    }

    private val refreshTick = MutableStateFlow(System.currentTimeMillis())
    private val searchQuery = MutableStateFlow("")
    private val loadedDeckLimit = MutableStateFlow(DECK_PAGE_SIZE)
    private val isLoadingMore = MutableStateFlow(false)
    private val isImporting = MutableStateFlow(false)
    private val importError = MutableStateFlow<String?>(null)
    private val snackbarMessage = MutableStateFlow<String?>(null)
    private val pendingCooldownLaunch = MutableStateFlow<DeckLaunchResult.InCooldown?>(null)
    private val pendingExport = MutableStateFlow<ExportedDeckFile?>(null)

    private val seededSignal = repository.isSeeded
        .filter { it }
        .distinctUntilChanged()

    private val debouncedQuery = searchQuery
        .map { it.trim() }
        .distinctUntilChanged()
        .debounce { query -> if (query.isEmpty()) 0L else 150L }
        .distinctUntilChanged()

    private val decksSnapshotFlow = combine(
        seededSignal,
        refreshTick,
        loadedDeckLimit,
        debouncedQuery
    ) { _, now, limit, query ->
        Triple(now, limit, query)
    }.flatMapLatest { (now, limit, query) ->
        if (query.isBlank()) {
            combine(
                repository.observeDecksWithStatsPaged(nowMillis = now, limit = limit),
                repository.observeDecksCount()
            ) { decks, totalCount ->
                DecksSnapshot(
                    decks = decks,
                    totalCount = totalCount,
                    nowMillis = now,
                    hasMoreDecks = decks.size < totalCount
                )
            }
        } else {
            repository.observeFilteredDecksWithStats(nowMillis = now, query = query)
                .map { filteredDecks ->
                    val sliced = filteredDecks.take(limit)
                    DecksSnapshot(
                        decks = sliced,
                        totalCount = filteredDecks.size,
                        nowMillis = now,
                        hasMoreDecks = sliced.size < filteredDecks.size
                    )
                }
        }
    }

    private val decksMetaFlow = combine(
        decksSnapshotFlow,
        isLoadingMore
    ) { snapshot, loadingMore ->
        if (loadingMore) {
            isLoadingMore.value = false
        }
        snapshot.copy(
            isLoadingMore = loadingMore && snapshot.hasMoreDecks
        )
    }

    private val baseUiFlow = combine(
        decksMetaFlow,
        searchQuery,
        isImporting,
        importError,
        snackbarMessage
    ) { snapshot, query, importing, error, message ->
        LibraryUiState(
            isLoading = false,
            searchQuery = query,
            decks = snapshot.decks,
            totalDecksCount = snapshot.totalCount,
            nowMillis = snapshot.nowMillis,
            hasMoreDecks = snapshot.hasMoreDecks,
            isLoadingMore = snapshot.isLoadingMore,
            isImporting = importing,
            importError = error,
            snackbarMessage = message
        )
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        baseUiFlow,
        pendingCooldownLaunch,
        pendingExport
    ) { base, cooldown, exportFile ->
        base.copy(
            pendingCooldownLaunch = cooldown,
            pendingExport = exportFile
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

    fun onSearchQueryChange(newQuery: String) {
        if (searchQuery.value == newQuery) return
        searchQuery.value = newQuery
        if (loadedDeckLimit.value != DECK_PAGE_SIZE) {
            loadedDeckLimit.value = DECK_PAGE_SIZE
        }
    }

    fun clearSearchQuery() {
        onSearchQueryChange("")
    }

    fun loadMoreDecks() {
        val current = uiState.value
        if (!current.hasMoreDecks || isLoadingMore.value) return
        isLoadingMore.value = true
        loadedDeckLimit.value += DECK_PAGE_SIZE
    }

    private data class DecksSnapshot(
        val decks: List<DeckWithStats>,
        val totalCount: Int,
        val nowMillis: Long,
        val hasMoreDecks: Boolean,
        val isLoadingMore: Boolean = false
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

    fun requestExportDeck(deckId: Long) {
        viewModelScope.launch {
            repository.exportDeckToJson(deckId).fold(
                onSuccess = { exported ->
                    pendingExport.value = exported
                },
                onFailure = { error ->
                    snackbarMessage.value = error.message ?: "No se pudo exportar el mazo"
                }
            )
        }
    }

    fun consumePendingExport() {
        pendingExport.value = null
    }

    /**
     * Writes the deck JSON to the destination chosen in the system file picker. The JSON is
     * regenerated here instead of being kept in UI state, so the export still works if the
     * Activity was recreated (rotation, or the system reclaiming memory) while the picker was open.
     */
    fun writeExportToUri(
        deckId: Long,
        uri: Uri,
        contentResolver: ContentResolver,
        successMessage: String,
        errorMessage: String
    ) {
        viewModelScope.launch {
            val result = repository.exportDeckToJson(deckId).mapCatching { exported ->
                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
                        writer.write(exported.jsonContent)
                    } ?: error("No se pudo abrir el destino seleccionado.")
                }
            }
            snackbarMessage.value = if (result.isSuccess) successMessage else errorMessage
        }
    }
}
