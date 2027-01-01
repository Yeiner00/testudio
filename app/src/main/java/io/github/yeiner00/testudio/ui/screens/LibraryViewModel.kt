package io.github.yeiner00.testudio.ui.screens

import android.content.ContentResolver
import android.content.res.Resources
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.yeiner00.testudio.R
import io.github.yeiner00.testudio.data.local.DeckWithStats
import io.github.yeiner00.testudio.data.model.DeckLaunchResult
import io.github.yeiner00.testudio.data.repository.ExportedDeckFile
import io.github.yeiner00.testudio.data.repository.GroupLayoutStore
import io.github.yeiner00.testudio.data.repository.QuizRepository
import io.github.yeiner00.testudio.domain.DeckSearchEngine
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

@Immutable
data class LibraryUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val decks: List<DeckWithStats> = emptyList(),
    /** Every group name in use, in the order the user gave them. */
    val groups: List<String> = emptyList(),
    val hasUngroupedDecks: Boolean = false,
    /** Collapsed groups; [GroupLayoutStore.UNGROUPED_KEY] stands for "Sin grupo". */
    val collapsedGroups: Set<String> = emptySet(),
    /** Every deck, ignoring search (used by the group editor). */
    val allDecks: List<DeckWithStats> = emptyList(),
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
    private val repository: QuizRepository,
    /** Application resources, for the messages this ViewModel builds itself. */
    private val resources: Resources
) : ViewModel() {

    private fun questionsText(count: Int): String =
        resources.getQuantityString(R.plurals.questions_count, count, count)

    private val invalidJsonMessage: String
        get() = resources.getString(R.string.import_error_invalid_json)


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

    private val groupLayout = repository.groupLayout

    private data class FilteredDecks(
        val decks: List<DeckWithStats>,
        val groups: List<String>,
        val hasUngrouped: Boolean,
        val collapsed: Set<String>,
        val allDecks: List<DeckWithStats>
    )

    // Waits for the sample decks to be seeded, then observes every deck. Search runs in
    // memory, so typing does not re-run the query.
    private val filteredDecks = combine(
        repository.isSeeded
            .filter { it }
            .distinctUntilChanged()
            .flatMapLatest { repository.observeDecksWithStats() },
        debouncedQuery,
        groupLayout.order,
        groupLayout.collapsed
    ) { decks, query, order, collapsed ->
        val groups = GroupLayoutStore.applyOrder(
            decks.map { it.groupName }.filter { it.isNotBlank() },
            order
        )
        val hasUngrouped = decks.any { it.groupName.isBlank() }
        val tokens = DeckSearchEngine.tokenize(query)
        val visible = if (tokens.isEmpty()) decks else decks.filter { DeckSearchEngine.matchesTitle(it.title, tokens) }
        FilteredDecks(visible, groups, hasUngrouped, collapsed, decks)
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
            collapsedGroups = filtered.collapsed,
            allDecks = filtered.allDecks,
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

    /** Shows or hides a group's decks; [GroupLayoutStore.UNGROUPED_KEY] toggles "Sin grupo". */
    fun toggleGroupCollapsed(key: String) {
        groupLayout.toggleCollapsed(key)
    }

    /** Moves a group one place up ([delta] = -1) or down (+1) in the library. */
    fun moveGroup(name: String, delta: Int) {
        val groups = uiState.value.groups
        val from = groups.indexOf(name)
        val to = from + delta
        if (from < 0 || to !in groups.indices) return
        groupLayout.setOrder(groups.toMutableList().apply { add(to, removeAt(from)) })
    }

    /** Moves a deck into [groupName]; blank removes it from its group. */
    fun setDeckGroup(deckId: Long, groupName: String) {
        viewModelScope.launch {
            repository.setDeckGroup(deckId, groupName)
        }
    }

    /** Renames a group; a blank [newName] deletes it (its decks become ungrouped). */
    fun renameGroup(oldName: String, newName: String) {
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
        // A second tap before the button is disabled would add the deck twice.
        if (isImporting.value) return
        viewModelScope.launch {
            isImporting.value = true
            importError.value = null
            val result = repository.importDeckFromJson(rawJson)
            isImporting.value = false
            result.fold(
                onSuccess = { (_, count) ->
                    snackbarMessage.value =
                        resources.getString(R.string.import_success_single, questionsText(count))
                    onSuccess()
                },
                onFailure = { error ->
                    importError.value = error.message ?: invalidJsonMessage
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
        if (isImporting.value) return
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
                            error.message ?: invalidJsonMessage
                        )
                    }
                )
            }
            isImporting.value = false

            if (importedDecks > 0) {
                snackbarMessage.value = if (importedDecks == 1) {
                    resources.getString(R.string.import_success_single, questionsText(importedQuestions))
                } else {
                    resources.getString(
                        R.string.import_success_many,
                        importedDecks,
                        questionsText(importedQuestions)
                    )
                }
            }
            if (failures.isEmpty()) {
                onAllImported()
            } else {
                val header = if (importedDecks > 0) {
                    resources.getString(
                        R.string.import_partial_header,
                        importedDecks,
                        importedDecks + failures.size
                    )
                } else if (failures.size == 1) {
                    null
                } else {
                    resources.getString(R.string.import_none_header)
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
                    snackbarMessage.value =
                        error.message ?: resources.getString(R.string.export_error_generic)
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
