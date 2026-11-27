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
import com.example.domain.DeckSearchEngine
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

    private val refreshTick = MutableStateFlow(System.currentTimeMillis())
    private val searchQuery = MutableStateFlow("")
    private val isImporting = MutableStateFlow(false)
    private val importError = MutableStateFlow<String?>(null)
    private val snackbarMessage = MutableStateFlow<String?>(null)
    private val pendingCooldownLaunch = MutableStateFlow<DeckLaunchResult.InCooldown?>(null)
    private val pendingExport = MutableStateFlow<ExportedDeckFile?>(null)

    private val debouncedQuery = searchQuery
        .map { it.trim() }
        .distinctUntilChanged()
        .debounce { query -> if (query.isEmpty()) 0L else 150L }

    // Waits for the sample decks to be seeded, then observes every deck. Search filters in
    // memory, so typing does not re-run the query.
    private val filteredDecks = combine(
        repository.isSeeded
            .filter { it }
            .distinctUntilChanged()
            .flatMapLatest { repository.observeDecksWithStats() },
        debouncedQuery
    ) { decks, query ->
        val tokens = DeckSearchEngine.tokenize(query)
        if (tokens.isEmpty()) {
            decks
        } else {
            decks.filter { DeckSearchEngine.matchesTitle(it.title, tokens) }
        }
    }

    private val decksState = combine(
        filteredDecks,
        searchQuery,
        refreshTick
    ) { decks, query, now ->
        LibraryUiState(
            isLoading = false,
            searchQuery = query,
            decks = decks,
            totalDecksCount = decks.size,
            nowMillis = now
        )
    }

    private val transientState = combine(
        isImporting,
        importError,
        snackbarMessage,
        pendingCooldownLaunch,
        pendingExport
    ) { importing, error, message, cooldown, exportFile ->
        TransientState(importing, error, message, cooldown, exportFile)
    }

    val uiState: StateFlow<LibraryUiState> = combine(decksState, transientState) { base, transient ->
        base.copy(
            isImporting = transient.isImporting,
            importError = transient.importError,
            snackbarMessage = transient.snackbarMessage,
            pendingCooldownLaunch = transient.pendingCooldownLaunch,
            pendingExport = transient.pendingExport
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = LibraryUiState()
        )

    private data class TransientState(
        val isImporting: Boolean,
        val importError: String?,
        val snackbarMessage: String?,
        val pendingCooldownLaunch: DeckLaunchResult.InCooldown?,
        val pendingExport: ExportedDeckFile?
    )

    /** Updates the clock used for "last completed" labels. */
    fun refreshNow() {
        refreshTick.value = System.currentTimeMillis()
    }

    fun onSearchQueryChange(newQuery: String) {
        searchQuery.value = newQuery
    }

    fun clearSearchQuery() {
        onSearchQueryChange("")
    }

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
        }
    }

    fun deleteDeck(deckId: Long) {
        viewModelScope.launch {
            repository.deleteDeck(deckId)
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
