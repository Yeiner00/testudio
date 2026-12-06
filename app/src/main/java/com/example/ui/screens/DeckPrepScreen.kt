package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.QuestionPayload
import com.example.data.model.QuestionType
import com.example.data.model.StudyQuestion
import com.example.domain.SpacedRepetitionEngine
import com.example.ui.theme.BackgroundPaper
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CobaltBorder
import com.example.ui.theme.CobaltSoft
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenBg
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.ui.theme.WarningAmberBorder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeckPrepScreen(
    viewModel: DeckPrepViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showResetConfirm by rememberSaveable { mutableStateOf(false) }
    val resetDoneMessage = stringResource(R.string.reset_cooldowns_done)

    LaunchedEffect(Unit) {
        viewModel.refreshNow()
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    Scaffold(
        containerColor = BackgroundPaper,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BackgroundPaper,
                    titleContentColor = InkPrimary
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_exit),
                            tint = InkPrimary
                        )
                    }
                },
                title = {
                    Text(
                        text = uiState.deckTitle.ifBlank { stringResource(R.string.edit_deck_title) },
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    TextButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reset_cooldowns_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = InkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_reset_cooldowns),
                            style = MaterialTheme.typography.labelMedium,
                            color = InkPrimary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        var availabilityMenuExpanded by remember { mutableStateOf(false) }
                        var typeMenuExpanded by remember { mutableStateOf(false) }

                        val availabilityLabel = when (uiState.availabilityFilter) {
                            AvailabilityFilter.ALL -> stringResource(R.string.filter_all, uiState.totalCount)
                            AvailabilityFilter.DUE -> stringResource(R.string.filter_due, uiState.dueCount)
                            AvailabilityFilter.LAPSED -> stringResource(R.string.filter_lapsed, uiState.lapsedCount)
                            AvailabilityFilter.FLAGGED -> stringResource(R.string.filter_flagged, uiState.flaggedCount)
                        }
                        val typeLabel = uiState.typeFilter?.let { stringResource(it.labelRes) }
                            ?: stringResource(R.string.filter_type_all_label)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterDropdownSelector(
                                label = availabilityLabel,
                                isActiveFilter = uiState.availabilityFilter != AvailabilityFilter.ALL,
                                expanded = availabilityMenuExpanded,
                                onExpandChange = { availabilityMenuExpanded = it },
                                testTag = "availability_filter_dropdown",
                                modifier = Modifier.weight(1f)
                            ) {
                                FilterDropdownOption(
                                    label = stringResource(R.string.filter_all, uiState.totalCount),
                                    selected = uiState.availabilityFilter == AvailabilityFilter.ALL,
                                    testTag = "filter_all_chip",
                                    onClick = {
                                        availabilityMenuExpanded = false
                                        viewModel.setAvailabilityFilter(AvailabilityFilter.ALL)
                                    }
                                )
                                FilterDropdownOption(
                                    label = stringResource(R.string.filter_due, uiState.dueCount),
                                    selected = uiState.availabilityFilter == AvailabilityFilter.DUE,
                                    testTag = "filter_due_chip",
                                    onClick = {
                                        availabilityMenuExpanded = false
                                        viewModel.setAvailabilityFilter(AvailabilityFilter.DUE)
                                    }
                                )
                                FilterDropdownOption(
                                    label = stringResource(R.string.filter_lapsed, uiState.lapsedCount),
                                    selected = uiState.availabilityFilter == AvailabilityFilter.LAPSED,
                                    testTag = "filter_lapsed_chip",
                                    onClick = {
                                        availabilityMenuExpanded = false
                                        viewModel.setAvailabilityFilter(AvailabilityFilter.LAPSED)
                                    }
                                )
                                FilterDropdownOption(
                                    label = stringResource(R.string.filter_flagged, uiState.flaggedCount),
                                    selected = uiState.availabilityFilter == AvailabilityFilter.FLAGGED,
                                    testTag = "filter_flagged_chip",
                                    onClick = {
                                        availabilityMenuExpanded = false
                                        viewModel.setAvailabilityFilter(AvailabilityFilter.FLAGGED)
                                    }
                                )
                            }

                            FilterDropdownSelector(
                                label = typeLabel,
                                isActiveFilter = uiState.typeFilter != null,
                                expanded = typeMenuExpanded,
                                onExpandChange = { typeMenuExpanded = it },
                                testTag = "type_filter_dropdown",
                                modifier = Modifier.weight(1f)
                            ) {
                                FilterDropdownOption(
                                    label = stringResource(R.string.type_all),
                                    selected = uiState.typeFilter == null,
                                    testTag = "type_all_chip",
                                    onClick = {
                                        typeMenuExpanded = false
                                        viewModel.setTypeFilter(null)
                                    }
                                )
                                QuestionType.entries.forEach { qType ->
                                    FilterDropdownOption(
                                        label = stringResource(qType.labelRes),
                                        selected = uiState.typeFilter == qType,
                                        testTag = "type_${qType.storageKey}_chip",
                                        onClick = {
                                            typeMenuExpanded = false
                                            viewModel.setTypeFilter(qType)
                                        }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.5.dp)
                                        .height(16.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(CobaltAccent)
                                )
                                Text(
                                    text = stringResource(R.string.prep_select_questions),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, HairlineBorder)
                            ) {
                                Text(
                                    text = "${uiState.activeCount}/${uiState.totalCount}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = InkSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        val allSelected = uiState.areAllFilteredSelected
                        val hasFiltered = uiState.filteredCount > 0
                        Surface(
                            onClick = { viewModel.toggleFilteredIncluded() },
                            enabled = hasFiltered,
                            shape = RoundedCornerShape(10.dp),
                            color = if (!allSelected && hasFiltered) CobaltSoft else SurfaceWhite,
                            border = BorderStroke(
                                1.dp,
                                if (!allSelected && hasFiltered) CobaltBorder.copy(alpha = 0.6f) else HairlineBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("toggle_all_questions_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (allSelected) Icons.Rounded.Close else Icons.Rounded.DoneAll,
                                    contentDescription = null,
                                    tint = when {
                                        !hasFiltered -> InkSecondary.copy(alpha = 0.5f)
                                        allSelected -> InkSecondary
                                        else -> CobaltAccent
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(
                                        if (allSelected) R.string.action_deselect_all else R.string.action_select_all
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = when {
                                        !hasFiltered -> InkSecondary.copy(alpha = 0.5f)
                                        allSelected -> InkSecondary
                                        else -> CobaltAccent
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        HorizontalDivider(
                            color = HairlineBorder,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }

                if (uiState.visibleQuestions.isEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.empty_filtered_questions),
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    itemsIndexed(uiState.visibleQuestions, key = { _, q -> q.id }) { index, question ->
                        val onToggle = remember(question.id, question.isIncluded) {
                            { viewModel.toggleQuestionIncluded(question) }
                        }
                        val onToggleFlag = remember(question.id, question.isFlagged) {
                            { viewModel.toggleQuestionFlagged(question) }
                        }
                        SelectableQuestionCard(
                            questionNumber = index + 1,
                            question = question,
                            isSelected = question.isIncluded,
                            nowMillis = uiState.nowMillis,
                            onToggle = onToggle,
                            onToggleFlag = onToggleFlag
                        )
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = SurfaceWhite,
            title = {
                Text(
                    text = stringResource(R.string.reset_cooldowns_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.reset_cooldowns_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        viewModel.resetCooldowns(resetDoneMessage)
                    },
                    modifier = Modifier.testTag("confirm_reset_cooldowns_button")
                ) {
                    Text(text = stringResource(R.string.action_reset), color = CobaltAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(text = stringResource(R.string.action_cancel), color = InkSecondary)
                }
            }
        )
    }
}

@Composable
private fun FilterDropdownSelector(
    label: String,
    isActiveFilter: Boolean,
    expanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    menuContent: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        Surface(
            onClick = { onExpandChange(true) },
            shape = RoundedCornerShape(10.dp),
            color = if (isActiveFilter) CobaltSoft else SurfaceWhite,
            border = BorderStroke(
                1.dp,
                if (isActiveFilter) CobaltBorder else HairlineBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isActiveFilter) CobaltAccent else InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (isActiveFilter) CobaltAccent else InkSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandChange(false) },
            containerColor = SurfaceWhite
        ) {
            menuContent()
        }
    }
}

@Composable
private fun FilterDropdownOption(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) CobaltAccent else InkPrimary
            )
        },
        trailingIcon = {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = CobaltAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        },
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectableQuestionCard(
    questionNumber: Int,
    question: StudyQuestion,
    isSelected: Boolean,
    nowMillis: Long,
    onToggle: () -> Unit,
    onToggleFlag: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = when {
            isSelected -> CobaltSoft
            question.isFlagged -> WarningAmberBg
            else -> SurfaceWhite
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "prep_card_bg"
    )
    val border by animateColorAsState(
        targetValue = when {
            isSelected -> CobaltBorder
            question.isFlagged -> WarningAmberBorder
            else -> HairlineBorder
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "prep_card_border"
    )

    val isDue = remember(question.nextReviewAt, nowMillis) { question.isDue(nowMillis) }
    val remainingText = remember(question.nextReviewAt, nowMillis) {
        SpacedRepetitionEngine.formatCooldownRemaining(question.nextReviewAt, nowMillis)
    }

    Surface(
        checked = isSelected,
        onCheckedChange = { onToggle() },
        shape = MaterialTheme.shapes.medium,
        color = bg,
        border = BorderStroke(if (isSelected || question.isFlagged) 1.5.dp else 1.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .semantics { role = Role.Checkbox }
            .testTag("select_question_${question.id}")
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                contentDescription = null,
                tint = if (isSelected) CobaltAccent else InkSecondary,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(22.dp)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (question.isFlagged) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = WarningAmberBg,
                            border = BorderStroke(1.dp, WarningAmberBorder),
                            modifier = Modifier.testTag("flagged_badge_${question.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = null,
                                    tint = WarningAmber,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = stringResource(R.string.badge_flagged_question),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = WarningAmber
                                )
                            }
                        }
                    }

                    val typeBadgeText = if (question.payload is QuestionPayload.MultipleChoice) {
                        stringResource(
                            R.string.type_multiple_with_count,
                            question.payload.correctIndices.size
                        )
                    } else {
                        stringResource(question.type.labelRes)
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = SurfaceMuted
                    ) {
                        Text(
                            text = typeBadgeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = InkPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    val (badgeBg, badgeColor, badgeText) = when {
                        question.needsReinforcement() && !isDue -> Triple(
                            WarningAmberBg,
                            WarningAmber,
                            stringResource(R.string.status_needs_review, remainingText)
                        )
                        isDue -> Triple(
                            CorrectGreenBg,
                            CorrectGreen,
                            stringResource(R.string.status_ready_now)
                        )
                        else -> Triple(
                            SurfaceMuted,
                            InkSecondary,
                            stringResource(R.string.status_cooldown, remainingText)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelMedium,
                                color = badgeColor
                            )
                        }
                    }
                }

                Text(
                    text = "$questionNumber. ${question.prompt}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onToggleFlag,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("prep_flag_button_${question.id}")
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            color = if (question.isFlagged) WarningAmberBg else SurfaceMuted.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(8.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (question.isFlagged) Icons.Rounded.Flag else Icons.Outlined.Flag,
                        contentDescription = stringResource(
                            if (question.isFlagged) R.string.action_unflag_question else R.string.action_flag_question
                        ),
                        tint = if (question.isFlagged) WarningAmber else InkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
