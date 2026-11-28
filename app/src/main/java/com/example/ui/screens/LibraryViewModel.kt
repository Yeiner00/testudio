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

/** A deck file picked by the user, already read into memory. */
data class JsonFileContent(val name: String, val content: String)

/** A picked file that could not be read or imported. */
data class JsonFileError(val name: String, val message: String)

/** Library filter by deck group. */
@Immutable
sealed interface GroupFilter {
    data object All : GroupFilter
    data object Ungrouped : GroupFilter
    data class Named(val name: String) : GroupFilter
}

@Immutable
data class LibraryUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val decks: List<DeckWithStats> = emptyList(),
    /** Every group name in use, sorted alphabetically. */
    val groups: List<String> = emptyList(),
    val hasUngroupedDecks: Boolean = false,
    /** Every deck, ignoring search and group filters (used by the group editor). */
    val allDecks: List<DeckWithStats> = emptyList(),
    val groupFilter: GroupFilter = GroupFilter.All,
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

    private val groupFilter = MutableStateFlow<GroupFilter>(GroupFilter.All)

    private data class FilteredDecks(
        val decks: List<DeckWithStats>,
        val groups: List<String>,
        val hasUngrouped: Boolean,
        val groupFilter: GroupFilter,
        val allDecks: List<DeckWithStats>
    )

    // Waits for the sample decks to be seeded, then observes every deck. Search and group
    // filters run in memory, so typing does not re-run the query.
    private val filteredDecks = combine(
        repository.isSeeded
            .filter { it }
            .distinctUntilChanged()
            .flatMapLatest { repository.observeDecksWithStats() },
        debouncedQuery,
        groupFilter
    ) { decks, query, requestedFilter ->
        val groups = decks.map { it.groupName }
            .filter { it.isNotBlank() }
            .distinct()
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
        val hasUngrouped = decks.any { it.groupName.isBlank() }
        // A filter whose group no longer exists (its last deck was moved or deleted) falls back to all.
        val filter = when (requestedFilter) {
            GroupFilter.All -> GroupFilter.All
            GroupFilter.Ungrouped -> if (hasUngrouped && groups.isNotEmpty()) requestedFilter else GroupFilter.All
            is GroupFilter.Named -> if (requestedFilter.name in groups) requestedFilter else GroupFilter.All
        }
        val tokens = DeckSearchEngine.tokenize(query)
        val visible = decks.filter { deck ->
            val matchesGroup = when (filter) {
                GroupFilter.All -> true
                GroupFilter.Ungrouped -> deck.groupName.isBlank()
                is GroupFilter.Named -> deck.groupName == filter.name
            }
            matchesGroup && (tokens.isEmpty() || DeckSearchEngine.matchesTitle(deck.title, tokens))
        }
        FilteredDecks(visible, groups, hasUngrouped, filter, decks)
    }

    private val decksState = combine(
        filteredDecks,
        searchQuery,
        refreshTick
    ) { filtered, query, now ->
        LibraryUiState(
            isLoading = false,
            searchQuery = query,
            decks = filtered.decks,
            groups = filtered.groups,
            hasUngroupedDecks = filtered.hasUngrouped,
            allDecks = filtered.allDecks,
            groupFilter = filtered.groupFilter,
            totalDecksCount = filtered.decks.size,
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

    fun selectGroupFilter(filter: GroupFilter) {
        groupFilter.value = filter
    }

    /** Moves a deck into [groupName]; blank removes it from its group. */
    fun setDeckGroup(deckId: Long, groupName: String) {
        viewModelScope.launch {
            repository.setDeckGroup(deckId, groupName)
        }
    }

    /** Renames a group; a blank [newName] deletes it (its decks become ungrouped). */
    fun renameGroup(oldName: String, newName: String) {
        val current = groupFilter.value
        if (current is GroupFilter.Named && current.name == oldName && newName.isNotBlank()) {
            groupFilter.value = GroupFilter.Named(newName.trim().replace(Regex("\\s+"), " "))
        }
        viewModelScope.launch {
            repository.renameGroup(oldName, newName)
        }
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

    /**
     * Imports several deck files in one go. Each file is imported on its own, so one invalid
     * file does not block the others. [onAllImported] runs only when every file succeeded;
     * otherwise the failed files and their errors are shown in the import sheet.
     */
    fun importJsonFiles(
        files: List<JsonFileContent>,
        readErrors: List<JsonFileError> = emptyList(),
        onAllImported: () -> Unit = {}
    ) {
        if (files.isEmpty() && readErrors.isEmpty()) return
        viewModelScope.launch {
            isImporting.value = true
            importError.value = null
            var importedDecks = 0
            var importedQuestions = 0
            val failures = readErrors.toMutableList()
            for (file in files) {
                repository.importDeckFromJson(file.content).fold(
                    onSuccess = { (_, count) ->
                        importedDecks++
                        importedQuestions += count
                    },
                    onFailure = { error ->
                        failures += JsonFileError(
                            file.name,
                            error.message ?: "Formato JSON no válido."
                        )
                    }
                )
            }
            isImporting.value = false

            if (importedDecks > 0) {
                snackbarMessage.value = if (importedDecks == 1) {
                    "Mazo importado con $importedQuestions preguntas"
                } else {
                    "$importedDecks mazos importados ($importedQuestions preguntas)"
                }
            }
            if (failures.isEmpty()) {
                onAllImported()
            } else {
                val header = if (importedDecks > 0) {
                    "Se importaron $importedDecks de ${importedDecks + failures.size} archivos. No se pudieron importar:"
                } else if (failures.size == 1) {
                    null
                } else {
                    "No se pudo importar ningún archivo:"
                }
                importError.value = if (header == null) {
                    "${failures[0].name}: ${failures[0].message}"
                } else {
                    buildString {
                        append(header)
                        failures.forEach { append("\n• ").append(it.name).append(": ").append(it.message) }
                    }
                }
            }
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
