package io.github.yeiner00.testudio.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Info
import androidx.core.content.edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.yeiner00.testudio.R
import io.github.yeiner00.testudio.data.local.DeckWithStats
import io.github.yeiner00.testudio.data.repository.GroupLayoutStore
import io.github.yeiner00.testudio.domain.SpacedRepetitionEngine
import io.github.yeiner00.testudio.ui.components.AiDeckWizardSheet
import io.github.yeiner00.testudio.ui.components.ImportDeckModalSheet
import io.github.yeiner00.testudio.ui.components.JsonGuideModalSheet
import io.github.yeiner00.testudio.ui.theme.BackgroundPaper
import io.github.yeiner00.testudio.ui.theme.CobaltAccent
import io.github.yeiner00.testudio.ui.theme.CobaltBorder
import io.github.yeiner00.testudio.ui.theme.CobaltSoft
import io.github.yeiner00.testudio.ui.theme.HairlineBorder
import io.github.yeiner00.testudio.ui.theme.HairlineBorderStrong
import io.github.yeiner00.testudio.ui.theme.InkPrimary
import io.github.yeiner00.testudio.ui.theme.InputBorder
import io.github.yeiner00.testudio.ui.theme.InkSecondary
import io.github.yeiner00.testudio.ui.theme.SurfaceMuted
import io.github.yeiner00.testudio.ui.theme.SurfaceWhite
import io.github.yeiner00.testudio.ui.theme.WarningAmber
import io.github.yeiner00.testudio.ui.theme.WrongRed

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onStartQuiz: (deckId: Long, questionIds: List<Long>) -> Unit,
    onEditDeck: (Long) -> Unit,
    onOpenDetails: (Long) -> Unit,
    onOpenDeckFlagged: (Long) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("testudio_prefs", 0) }
    var infoPage by rememberSaveable {
        mutableStateOf(if (preferences.getBoolean("welcome_complete", false)) InfoPage.Library else InfoPage.Welcome)
    }
    if (infoPage != InfoPage.Library) {
        TestudioInfo(infoPage, onNavigate = { infoPage = it }, onStart = {
            preferences.edit { putBoolean("welcome_complete", true) }
            infoPage = InfoPage.Library
        })
        return
    }
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    // Saveable: Android may recreate the app while the user is in the AI app or the file picker,
    // and the sheet has to be there to receive the answer or the file.
    var showImportSheet by rememberSaveable { mutableStateOf(false) }
    var showGuideSheet by rememberSaveable { mutableStateOf(false) }
    var showAiWizard by rememberSaveable { mutableStateOf(false) }
    var showPasteSheet by rememberSaveable { mutableStateOf(false) }
    var deckPendingDelete by remember { mutableStateOf<DeckWithStats?>(null) }
    var deckPendingLimitPicker by remember { mutableStateOf<DeckWithStats?>(null) }
    var deckPendingGroup by remember { mutableStateOf<DeckWithStats?>(null) }
    var groupPendingEdit by rememberSaveable { mutableStateOf<String?>(null) }
    // Saveable so it survives the Activity being recreated while the file picker is open.
    var pendingExportDeckId by rememberSaveable { mutableStateOf<Long?>(null) }
    val noActiveMessage = stringResource(R.string.no_active_questions_message)
    val exportSuccessMessage = stringResource(R.string.export_json_success)
    val exportErrorMessage = stringResource(R.string.export_json_error)

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val deckId = pendingExportDeckId
        pendingExportDeckId = null
        if (uri != null && deckId != null) {
            viewModel.writeExportToUri(
                deckId = deckId,
                uri = uri,
                contentResolver = context.contentResolver,
                successMessage = exportSuccessMessage,
                errorMessage = exportErrorMessage
            )
        }
    }

    LaunchedEffect(uiState.pendingExport) {
        val exportFile = uiState.pendingExport ?: return@LaunchedEffect
        pendingExportDeckId = exportFile.deckId
        viewModel.consumePendingExport()
        createDocumentLauncher.launch(exportFile.fileName)
    }

    // Keeps "today / yesterday" labels correct when returning to the app on another day.
    LifecycleResumeEffect(Unit) {
        viewModel.refreshNow()
        onPauseOrDispose { }
    }

    LaunchedEffect(uiState.searchQuery) {
        if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeSnackbar()
        }
    }

    Scaffold(
        containerColor = BackgroundPaper,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showImportSheet = true },
                shape = RoundedCornerShape(16.dp),
                containerColor = InkPrimary,
                contentColor = BackgroundPaper,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("import_json_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.action_import_json),
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp)
                ) {
                    // The book is decorative. Only the wordmark announces the app name.
                    Image(
                        painter = painterResource(id = R.drawable.testudio_book),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(52.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.testudio_name),
                            contentDescription = stringResource(R.string.library_title),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.height(30.dp)
                        )
                        Text(
                            text = stringResource(R.string.library_tagline),
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                    }
                    IconButton(onClick = { infoPage = InfoPage.About }) {
                        Icon(Icons.Outlined.Info, stringResource(R.string.about_title), tint = InkSecondary)
                    }
                }

                AnimatedVisibility(
                    visible = !uiState.isLoading,
                    enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        DeckSearchBar(
                            query = uiState.searchQuery,
                            onQueryChange = viewModel::onSearchQueryChange,
                            onClear = viewModel::clearSearchQuery,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(top = 4.dp, bottom = 10.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(top = 4.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.section_my_decks),
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary
                            )

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.testTag("decks_count_badge")
                            ) {
                                Text(
                                    text = pluralStringResource(
                                        R.plurals.decks_count,
                                        uiState.totalDecksCount,
                                        uiState.totalDecksCount
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        // Decks are listed under a header per group, in the user's order, with
                        // "Sin grupo" last. While searching every group is shown open.
                        val ungroupedLabel = stringResource(R.string.group_ungrouped)
                        val isSearching = uiState.searchQuery.isNotBlank()
                        val sections = remember(uiState.decks, uiState.groups, ungroupedLabel) {
                            if (uiState.groups.isEmpty()) {
                                listOf(DeckSection(null, null, GroupLayoutStore.UNGROUPED_KEY, uiState.decks))
                            } else {
                                val byGroup = uiState.decks.groupBy { it.groupName }
                                val named = uiState.groups.mapNotNull { name ->
                                    byGroup[name]?.let { DeckSection(name, name, name, it) }
                                }
                                val ungrouped = byGroup[""]
                                    ?.let { listOf(DeckSection(ungroupedLabel, null, GroupLayoutStore.UNGROUPED_KEY, it)) }
                                    .orEmpty()
                                named + ungrouped
                            }
                        }

                        LazyColumn(
                            state = listState,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (uiState.decks.isEmpty()) {
                                item(key = "empty_state") {
                                    if (uiState.searchQuery.isNotBlank()) {
                                        EmptySearchResultsCard(
                                            query = uiState.searchQuery.trim(),
                                            onClearSearch = viewModel::clearSearchQuery
                                        )
                                    } else {
                                        EmptyLibraryMinimalCard(
                                            onCreateWithAi = { showAiWizard = true },
                                            onImport = { showImportSheet = true }
                                        )
                                    }
                                }
                            } else sections.forEach { (header, groupName, collapseKey, sectionDecks) ->
                                val isCollapsed = header != null && !isSearching && collapseKey in uiState.collapsedGroups
                                if (header != null) {
                                    item(key = "group_header_$collapseKey", contentType = "group_header") {
                                        val position = groupName?.let { uiState.groups.indexOf(it) } ?: -1
                                        GroupSectionHeader(
                                            title = header,
                                            count = sectionDecks.size,
                                            collapsed = isCollapsed,
                                            onToggleCollapsed = { viewModel.toggleGroupCollapsed(collapseKey) },
                                            onEdit = groupName?.let { name -> { groupPendingEdit = name } },
                                            onMoveUp = groupName
                                                ?.takeIf { position > 0 }
                                                ?.let { name -> { viewModel.moveGroup(name, -1) } },
                                            onMoveDown = groupName
                                                ?.takeIf { position in 0 until uiState.groups.lastIndex }
                                                ?.let { name -> { viewModel.moveGroup(name, 1) } },
                                            modifier = Modifier.animateItem()
                                        )
                                    }
                                }
                                if (!isCollapsed) items(sectionDecks, key = { it.id }, contentType = { "deck" }) { deck ->
                                    val onCardClick = remember(deck.id, noActiveMessage) {
                                        {
                                            viewModel.onDeckCardClicked(
                                                deckId = deck.id,
                                                noActiveMessage = noActiveMessage,
                                                onLaunchQuiz = onStartQuiz
                                            )
                                        }
                                    }
                                    val onSelectCountClick = remember(deck) { { deckPendingLimitPicker = deck } }
                                    val onEditClick = remember(deck.id) { { onEditDeck(deck.id) } }
                                    val onFlaggedClick = remember(deck.id) { { onOpenDeckFlagged(deck.id) } }
                                    val onDetailsClick = remember(deck.id) { { onOpenDetails(deck.id) } }
                                    val onExportClick = remember(deck.id) { { viewModel.requestExportDeck(deck.id) } }
                                    val onDeleteClick = remember(deck) { { deckPendingDelete = deck } }
                                    val onGroupClick = remember(deck) { { deckPendingGroup = deck } }

                                    DeckCard(
                                        modifier = Modifier.animateItem(),
                                        deck = deck,
                                        nowMillis = uiState.nowMillis,
                                        onCardClick = onCardClick,
                                        onSelectCountClick = onSelectCountClick,
                                        onGroupClick = onGroupClick,
                                        onEditClick = onEditClick,
                                        onFlaggedClick = onFlaggedClick,
                                        onDetailsClick = onDetailsClick,
                                        onExportClick = onExportClick,
                                        onDeleteClick = onDeleteClick
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showImportSheet) {
        ImportDeckModalSheet(
            importError = uiState.importError,
            isImporting = uiState.isImporting,
            onDismiss = {
                viewModel.clearImportError()
                showImportSheet = false
            },
            onClearError = { viewModel.clearImportError() },
            onImportFiles = { files, readErrors ->
                viewModel.importJsonFiles(files, readErrors) {
                    showImportSheet = false
                }
            },
            onOpenGuide = { showGuideSheet = true },
            onOpenAiWizard = {
                viewModel.clearImportError()
                showImportSheet = false
                showAiWizard = true
            },
            onOpenPaste = {
                viewModel.clearImportError()
                showImportSheet = false
                showPasteSheet = true
            }
        )
    }

    if (showAiWizard || showPasteSheet) {
        val pasteOnly = showPasteSheet
        key(pasteOnly) {
            AiDeckWizardSheet(
                importError = uiState.importError,
                isImporting = uiState.isImporting,
                pasteOnly = pasteOnly,
                onDismiss = {
                    viewModel.clearImportError()
                    showAiWizard = false
                    showPasteSheet = false
                },
                onClearError = { viewModel.clearImportError() },
                onImport = { raw ->
                    viewModel.importJson(raw) {
                        showAiWizard = false
                        showPasteSheet = false
                    }
                }
            )
        }
    }

    if (showGuideSheet) {
        val copiedMsg = stringResource(R.string.template_copied)
        JsonGuideModalSheet(
            onDismiss = { showGuideSheet = false },
            onTemplateCopied = {
                viewModel.showMessage(copiedMsg)
            }
        )
    }

    deckPendingLimitPicker?.let { target ->
        val maxAvailable = if (target.activeQuestions > 0) target.activeQuestions else target.totalQuestions
        val options = SpacedRepetitionEngine.availableQuestionCountOptions(maxAvailable)
        val currentEffective = target.effectiveQuestionLimit

        AlertDialog(
            onDismissRequest = { deckPendingLimitPicker = null },
            containerColor = SurfaceWhite,
            title = {
                Text(
                    text = stringResource(R.string.question_count_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.question_count_dialog_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                    options.forEach { countOption ->
                        val isSelected = countOption == currentEffective
                        Surface(
                            onClick = {
                                viewModel.updateDeckQuestionLimit(target.id, countOption)
                                deckPendingLimitPicker = null
                            },
                            shape = MaterialTheme.shapes.medium,
                            color = if (isSelected) CobaltSoft else SurfaceWhite,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) CobaltBorder else HairlineBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("question_count_option_$countOption")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.question_count_option, countOption),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isSelected) CobaltAccent else InkPrimary
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = CobaltAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { deckPendingLimitPicker = null }) {
                    Text(
                        text = stringResource(R.string.action_close),
                        color = InkSecondary
                    )
                }
            }
        )
    }

    uiState.pendingCooldownLaunch?.let { cooldown ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissCooldownDialog() },
            containerColor = SurfaceWhite,
            title = {
                Text(
                    text = stringResource(R.string.cooldown_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.cooldown_dialog_message, cooldown.nextAvailableInText),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.dismissCooldownDialog()
                        onStartQuiz(cooldown.deckId, cooldown.activeQuestionIds)
                    },
                    modifier = Modifier.testTag("practice_anyway_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_practice_anyway),
                        color = CobaltAccent
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissCooldownDialog() }) {
                    Text(
                        text = stringResource(R.string.action_close),
                        color = InkSecondary
                    )
                }
            }
        )
    }

    groupPendingEdit?.let { groupName ->
        val groupDecks = uiState.allDecks.filter { it.groupName == groupName }
        // The group is gone once its last deck is removed (or it was renamed elsewhere).
        LaunchedEffect(groupName, groupDecks.isEmpty(), uiState.isLoading) {
            if (!uiState.isLoading && groupDecks.isEmpty()) groupPendingEdit = null
        }
        EditGroupDialog(
            groupName = groupName,
            decks = groupDecks,
            onDismiss = { groupPendingEdit = null },
            onRemoveDeck = { deckId -> viewModel.setDeckGroup(deckId, "") },
            onRename = { newName ->
                if (newName != groupName) viewModel.renameGroup(groupName, newName)
                groupPendingEdit = null
            },
            onDeleteGroup = {
                viewModel.renameGroup(groupName, "")
                groupPendingEdit = null
            }
        )
    }

    deckPendingGroup?.let { target ->
        MoveToGroupDialog(
            currentGroup = target.groupName,
            existingGroups = uiState.groups,
            onDismiss = { deckPendingGroup = null },
            onConfirm = { groupName ->
                viewModel.setDeckGroup(target.id, groupName)
                deckPendingGroup = null
            }
        )
    }

    deckPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { deckPendingDelete = null },
            containerColor = SurfaceWhite,
            title = {
                Text(
                    text = stringResource(R.string.delete_deck_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.delete_deck_message, target.title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteDeck(target.id)
                        deckPendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_deck_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = WrongRed
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deckPendingDelete = null }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = InkSecondary
                    )
                }
            }
        )
    }
}

@Composable
private fun DeckCard(
    deck: DeckWithStats,
    nowMillis: Long,
    onCardClick: () -> Unit,
    onSelectCountClick: () -> Unit,
    onGroupClick: () -> Unit,
    onEditClick: () -> Unit,
    onFlaggedClick: () -> Unit,
    onDetailsClick: () -> Unit,
    onExportClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val lastCompletedText = rememberLastCompletedText(deck.lastCompletedAt, nowMillis)

    Surface(
        onClick = onCardClick,
        shape = MaterialTheme.shapes.large,
        color = SurfaceMuted,
        border = BorderStroke(1.dp, HairlineBorderStrong),
        modifier = modifier
            .fillMaxWidth()
            .testTag("deck_card_${deck.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 2.dp, end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = deck.title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = InkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (deck.description.isNotBlank()) {
                        Text(
                            text = deck.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = null,
                            tint = CobaltAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (deck.totalQuestions == 1) {
                                stringResource(R.string.deck_questions_single)
                            } else {
                                stringResource(R.string.deck_questions_plural, deck.totalQuestions)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = CobaltAccent,
                            maxLines = 1
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(12.dp)
                            .background(HairlineBorderStrong)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = InkSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = lastCompletedText,
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("deck_menu_${deck.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.deck_menu_description),
                            tint = InkSecondary
                        )
                    }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = SurfaceWhite
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(
                                    R.string.menu_question_count,
                                    deck.effectiveQuestionLimit
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.FormatListNumbered,
                                contentDescription = null,
                                tint = InkPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onSelectCountClick()
                        },
                        modifier = Modifier.testTag("menu_question_count_${deck.id}")
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (deck.groupName.isNotBlank()) {
                                    stringResource(R.string.menu_group_current, deck.groupName)
                                } else {
                                    stringResource(R.string.menu_move_to_group)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Folder,
                                contentDescription = null,
                                tint = InkPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onGroupClick()
                        },
                        modifier = Modifier.testTag("menu_group_${deck.id}")
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.menu_edit_deck),
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                tint = InkPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onEditClick()
                        },
                        modifier = Modifier.testTag("menu_edit_${deck.id}")
                    )
                    DropdownMenuItem(
                        text = {
                            val hasFlagged = deck.flaggedQuestions > 0
                            Text(
                                text = if (hasFlagged) {
                                    stringResource(R.string.menu_flagged_questions_count, deck.flaggedQuestions)
                                } else {
                                    stringResource(R.string.menu_flagged_questions)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkPrimary
                            )
                        },
                        leadingIcon = {
                            val hasFlagged = deck.flaggedQuestions > 0
                            Icon(
                                imageVector = if (hasFlagged) Icons.Rounded.Flag else Icons.Outlined.Flag,
                                contentDescription = null,
                                tint = if (hasFlagged) WarningAmber else InkPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onFlaggedClick()
                        },
                        modifier = Modifier.testTag("menu_flagged_${deck.id}")
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.menu_deck_details),
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.BarChart,
                                contentDescription = null,
                                tint = InkPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDetailsClick()
                        },
                        modifier = Modifier.testTag("menu_details_${deck.id}")
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.menu_export_json),
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.FileDownload,
                                contentDescription = null,
                                tint = InkPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onExportClick()
                        },
                        modifier = Modifier.testTag("menu_export_${deck.id}")
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.menu_delete_deck),
                                style = MaterialTheme.typography.bodyMedium,
                                color = WrongRed
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = WrongRed
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDeleteClick()
                        },
                        modifier = Modifier.testTag("menu_delete_${deck.id}")
                    )
                }
            }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = InkSecondary,
                    modifier = Modifier
                        .padding(bottom = 2.dp)
                        .size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun rememberLastCompletedText(lastCompletedAt: Long?, nowMillis: Long): String {
    if (lastCompletedAt == null || lastCompletedAt <= 0L) {
        return stringResource(R.string.deck_last_completed_never)
    }
    val daysDiff = remember(lastCompletedAt, nowMillis) {
        val nowCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val thenCal = Calendar.getInstance().apply {
            timeInMillis = lastCompletedAt
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        ((nowCal.timeInMillis - thenCal.timeInMillis) / 86_400_000L).toInt().coerceAtLeast(0)
    }
    return when {
        daysDiff == 0 -> stringResource(R.string.deck_last_completed_today)
        daysDiff == 1 -> stringResource(R.string.deck_last_completed_yesterday)
        daysDiff < 30 -> stringResource(R.string.deck_last_completed_days, daysDiff)
        else -> {
            val dateText = remember(lastCompletedAt) {
                SimpleDateFormat("d MMM", Locale.forLanguageTag("es")).format(Date(lastCompletedAt))
            }
            stringResource(R.string.deck_last_completed_date, dateText)
        }
    }
}

@Composable
private fun DeckSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.medium
    val colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = SurfaceWhite,
        unfocusedContainerColor = SurfaceWhite,
        focusedBorderColor = CobaltBorder,
        unfocusedBorderColor = InputBorder,
        cursorColor = CobaltAccent,
        focusedTextColor = InkPrimary,
        unfocusedTextColor = InkPrimary
    )

    // BasicTextField + Material decoration instead of OutlinedTextField: the latter enforces a
    // 56dp min height, while a list filter reads lighter at 48dp (still the minimum touch target).
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = InkPrimary),
        cursorBrush = SolidColor(CobaltAccent),
        interactionSource = interactionSource,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = { focusManager.clearFocus() }
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag("deck_search_input")
    ) { innerTextField ->
        OutlinedTextFieldDefaults.DecorationBox(
            value = query,
            innerTextField = innerTextField,
            enabled = true,
            singleLine = true,
            visualTransformation = VisualTransformation.None,
            interactionSource = interactionSource,
            colors = colors,
            contentPadding = OutlinedTextFieldDefaults.contentPadding(top = 0.dp, bottom = 0.dp),
            container = {
                OutlinedTextFieldDefaults.Container(
                    enabled = true,
                    isError = false,
                    interactionSource = interactionSource,
                    colors = colors,
                    shape = shape
                )
            },
            placeholder = {
                Text(
                    text = stringResource(R.string.search_decks_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = if (query.isNotEmpty()) CobaltAccent else InkSecondary,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            onClear()
                            focusManager.clearFocus()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.search_clear_description),
                            tint = InkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        )
    }
}

@Composable
private fun EmptySearchResultsCard(
    query: String,
    onClearSearch: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = SurfaceWhite,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("empty_search_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceMuted),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SearchOff,
                    contentDescription = null,
                    tint = InkSecondary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = stringResource(R.string.empty_search_title),
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary
            )
            Text(
                text = stringResource(R.string.empty_search_subtitle, query),
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center
            )
            OutlinedButton(
                onClick = onClearSearch,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, HairlineBorderStrong),
                modifier = Modifier
                    .padding(top = 4.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("empty_search_clear_button")
            ) {
                Text(
                    text = stringResource(R.string.action_clear_search),
                    style = MaterialTheme.typography.labelLarge,
                    color = InkPrimary
                )
            }
        }
    }
}

@Composable
private fun EmptyLibraryMinimalCard(
    onCreateWithAi: () -> Unit,
    onImport: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = SurfaceWhite,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceMuted),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    tint = InkPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = stringResource(R.string.empty_library_title),
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary
            )
            Text(
                text = stringResource(R.string.empty_library_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onCreateWithAi,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = InkPrimary,
                    contentColor = BackgroundPaper
                ),
                modifier = Modifier
                    .padding(top = 4.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("empty_library_ai_button")
            ) {
                Text(
                    text = stringResource(R.string.action_create_with_ai),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            TextButton(
                onClick = onImport,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("empty_library_import_button")
            ) {
                Text(
                    text = stringResource(R.string.action_import_json),
                    style = MaterialTheme.typography.labelLarge,
                    color = CobaltAccent
                )
            }
        }
    }
}

/** A block of decks in the library list, optionally under a header. */
private data class DeckSection(
    /** Header text; null when the library has no groups and decks are listed plainly. */
    val title: String?,
    /** Group name, or null for "Sin grupo" (which can't be edited or moved). */
    val groupName: String?,
    /** Key that remembers whether the section is collapsed. */
    val collapseKey: String,
    val decks: List<DeckWithStats>
)

/**
 * Tapping the row folds or unfolds the group; tapping its name edits it; a long press offers
 * to move it up or down.
 */
@Composable
private fun GroupSectionHeader(
    title: String,
    count: Int,
    collapsed: Boolean,
    onToggleCollapsed: () -> Unit,
    onEdit: (() -> Unit)?,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    var moveMenuOpen by remember { mutableStateOf(false) }
    val canMove = onMoveUp != null || onMoveDown != null
    val openMoveMenu: (() -> Unit)? = if (canMove) ({ moveMenuOpen = true }) else null
    val moveLabel = stringResource(R.string.group_move)
    val chevronRotation by animateFloatAsState(
        targetValue = if (collapsed) -90f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "group_chevron"
    )

    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .combinedClickable(
                    onClickLabel = stringResource(
                        if (collapsed) R.string.group_expand else R.string.group_collapse
                    ),
                    onLongClickLabel = moveLabel,
                    onLongClick = openMoveMenu,
                    onClick = onToggleCollapsed
                )
                .testTag("group_header_$title"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = InkSecondary,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(chevronRotation)
            )
            Icon(
                imageVector = Icons.Outlined.Folder,
                contentDescription = null,
                tint = InkSecondary,
                modifier = Modifier.size(16.dp)
            )
            // Own row, so the name takes the width it needs and the line gets all the rest. As
            // weighted siblings they would split the space in half.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .then(
                            if (onEdit != null) {
                                Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .combinedClickable(
                                        onClickLabel = stringResource(R.string.group_edit_title),
                                        onLongClickLabel = moveLabel,
                                        onLongClick = openMoveMenu,
                                        onClick = onEdit
                                    )
                                    .testTag("group_name_$title")
                            } else {
                                Modifier
                            }
                        )
                        .padding(horizontal = 4.dp, vertical = 12.dp)
                )
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp)
                    .height(1.dp)
                    .background(HairlineBorder)
            )
        }

        DropdownMenu(
            expanded = moveMenuOpen,
            onDismissRequest = { moveMenuOpen = false },
            containerColor = SurfaceWhite
        ) {
            if (onMoveUp != null) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.group_move_up),
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPrimary
                        )
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Outlined.ArrowUpward, contentDescription = null, tint = InkPrimary)
                    },
                    onClick = {
                        moveMenuOpen = false
                        onMoveUp()
                    },
                    modifier = Modifier.testTag("group_move_up_$title")
                )
            }
            if (onMoveDown != null) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.group_move_down),
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPrimary
                        )
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Outlined.ArrowDownward, contentDescription = null, tint = InkPrimary)
                    },
                    onClick = {
                        moveMenuOpen = false
                        onMoveDown()
                    },
                    modifier = Modifier.testTag("group_move_down_$title")
                )
            }
        }
    }
}

/** Rename a group, take decks out of it, or delete it (its decks are kept, without a group). */
@Composable
private fun EditGroupDialog(
    groupName: String,
    decks: List<DeckWithStats>,
    onDismiss: () -> Unit,
    onRemoveDeck: (Long) -> Unit,
    onRename: (String) -> Unit,
    onDeleteGroup: () -> Unit
) {
    var name by rememberSaveable(groupName) { mutableStateOf(groupName) }
    var confirmDelete by remember { mutableStateOf(false) }
    val trimmed = name.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        title = {
            Text(
                text = stringResource(R.string.group_edit_title),
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.group_edit_name_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = InkPrimary
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = { if (trimmed.isNotEmpty()) onRename(trimmed) }
                    ),
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceWhite,
                        focusedBorderColor = CobaltBorder,
                        unfocusedBorderColor = InputBorder,
                        cursorColor = CobaltAccent,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_group_name_input")
                )

                Text(
                    text = stringResource(R.string.group_edit_decks_label, decks.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = InkPrimary,
                    modifier = Modifier.padding(top = 8.dp)
                )
                decks.forEach { deck ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = SurfaceMuted,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = deck.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onRemoveDeck(deck.id) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("remove_from_group_${deck.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.group_remove_deck, deck.title),
                                    tint = InkSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (!confirmDelete) {
                    TextButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.testTag("delete_group_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOff,
                            contentDescription = null,
                            tint = WrongRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.group_delete),
                            color = WrongRed,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = SurfaceMuted,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 12.dp)) {
                            Text(
                                text = stringResource(R.string.group_delete_confirm, groupName),
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary,
                                modifier = Modifier.padding(end = 10.dp)
                            )
                            Row(modifier = Modifier.align(Alignment.End)) {
                                TextButton(onClick = { confirmDelete = false }) {
                                    Text(text = stringResource(R.string.action_cancel), color = InkSecondary)
                                }
                                TextButton(
                                    onClick = onDeleteGroup,
                                    modifier = Modifier.testTag("confirm_delete_group_button")
                                ) {
                                    Text(text = stringResource(R.string.group_delete), color = WrongRed)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onRename(trimmed) },
                enabled = trimmed.isNotEmpty(),
                modifier = Modifier.testTag("save_group_button")
            ) {
                Text(
                    text = stringResource(R.string.action_save),
                    color = if (trimmed.isNotEmpty()) CobaltAccent else InkSecondary.copy(alpha = 0.5f)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_close), color = InkSecondary)
            }
        }
    )
}

@Composable
private fun MoveToGroupDialog(
    currentGroup: String,
    existingGroups: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var newGroupName by rememberSaveable { mutableStateOf("") }
    val trimmedNew = newGroupName.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        title = {
            Text(
                text = stringResource(R.string.group_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.group_dialog_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
                val options = listOf("") + existingGroups
                options.forEach { option ->
                    val isSelected = option == currentGroup
                    Surface(
                        onClick = { onConfirm(option) },
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelected) CobaltSoft else SurfaceWhite,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) CobaltBorder else HairlineBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag(if (option.isEmpty()) "group_option_none" else "group_option_$option")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (option.isEmpty()) Icons.Outlined.FolderOff else Icons.Outlined.Folder,
                                contentDescription = null,
                                tint = if (isSelected) CobaltAccent else InkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = option.ifEmpty { stringResource(R.string.group_ungrouped) },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isSelected) CobaltAccent else InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = CobaltAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.group_new_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = InkPrimary,
                    modifier = Modifier.padding(top = 8.dp)
                )
                OutlinedTextField(
                    value = newGroupName,
                    onValueChange = { newGroupName = it.take(40) },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.group_new_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = { if (trimmedNew.isNotEmpty()) onConfirm(trimmedNew) }
                    ),
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceWhite,
                        focusedBorderColor = CobaltBorder,
                        unfocusedBorderColor = InputBorder,
                        cursorColor = CobaltAccent,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_group_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(trimmedNew) },
                enabled = trimmedNew.isNotEmpty(),
                modifier = Modifier.testTag("create_group_button")
            ) {
                Text(
                    text = stringResource(R.string.action_create_group),
                    color = if (trimmedNew.isNotEmpty()) CobaltAccent else InkSecondary.copy(alpha = 0.5f)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = InkSecondary
                )
            }
        }
    )
}
