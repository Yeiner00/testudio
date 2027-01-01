package io.github.yeiner00.testudio.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.yeiner00.testudio.R
import io.github.yeiner00.testudio.data.model.QuestionPayload
import io.github.yeiner00.testudio.data.model.QuestionType
import io.github.yeiner00.testudio.data.model.StudyQuestion
import io.github.yeiner00.testudio.domain.QuizEvaluator
import io.github.yeiner00.testudio.ui.theme.BackgroundPaper
import io.github.yeiner00.testudio.ui.theme.CorrectGreen
import io.github.yeiner00.testudio.ui.theme.HairlineBorder
import io.github.yeiner00.testudio.ui.theme.InkPrimary
import io.github.yeiner00.testudio.ui.theme.InkSecondary
import io.github.yeiner00.testudio.ui.theme.SurfaceMuted
import io.github.yeiner00.testudio.ui.theme.SurfaceWhite
import io.github.yeiner00.testudio.ui.theme.WarningAmber
import io.github.yeiner00.testudio.ui.theme.WarningAmberBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlaggedQuestionsScreen(
    viewModel: FlaggedQuestionsViewModel,
    onBack: () -> Unit,
    onStartPractice: (deckId: Long, questionIds: List<Long>) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = BackgroundPaper,
        contentWindowInsets = WindowInsets.safeDrawing,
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
                            .testTag("flagged_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_exit),
                            tint = InkPrimary
                        )
                    }
                },
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = null,
                                tint = WarningAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (uiState.totalFlaggedCount > 0) {
                                    stringResource(
                                        R.string.flagged_category_chip_count,
                                        uiState.totalFlaggedCount
                                    )
                                } else {
                                    stringResource(R.string.flagged_category_title)
                                },
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (uiState.deckTitle.isNotBlank()) {
                            Text(
                                text = uiState.deckTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (uiState.visibleItems.isNotEmpty()) {
                Surface(
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = {
                                viewModel.launchPayloadForVisible()?.let { (deckId, ids) ->
                                    onStartPractice(deckId, ids)
                                }
                            },
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = InkPrimary,
                                contentColor = BackgroundPaper
                            ),
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("practice_flagged_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    R.string.action_practice_flagged,
                                    uiState.visibleItems.size
                                ),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedVisibility(
                visible = !uiState.isLoading,
                enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (uiState.totalFlaggedCount > 0) {
                            item(key = "flagged_type_filters") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FlaggedCategoryChip(
                                        selected = uiState.typeFilter == null,
                                        label = stringResource(R.string.type_all),
                                        testTag = "flagged_type_all",
                                        onClick = { viewModel.setTypeFilter(null) }
                                    )
                                    QuestionType.entries.forEach { qType ->
                                        FlaggedCategoryChip(
                                            selected = uiState.typeFilter == qType,
                                            label = stringResource(qType.labelRes),
                                            testTag = "flagged_type_${qType.storageKey}",
                                            onClick = { viewModel.setTypeFilter(qType) }
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.totalFlaggedCount == 0) {
                            item(key = "flagged_empty") {
                                EmptyFlaggedCard()
                            }
                        } else if (uiState.visibleItems.isEmpty()) {
                            item(key = "flagged_filtered_empty") {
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
                            items(uiState.visibleItems, key = { it.id }) { question ->
                                FlaggedQuestionCard(
                                    question = question,
                                    onUnflag = { viewModel.unflagQuestion(question.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlaggedCategoryChip(
    selected: Boolean,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = InkPrimary,
            selectedLabelColor = BackgroundPaper,
            containerColor = SurfaceWhite,
            labelColor = InkSecondary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = HairlineBorder,
            selectedBorderColor = InkPrimary
        ),
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
private fun FlaggedQuestionCard(
    question: StudyQuestion,
    onUnflag: () -> Unit
) {
    var expanded by remember(question.id) { mutableStateOf(false) }
    val answerSummary = remember(question) { QuizEvaluator.correctSummary(question) }

    Surface(
        onClick = { expanded = !expanded },
        shape = MaterialTheme.shapes.large,
        color = SurfaceWhite,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("flagged_card_${question.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                            color = InkSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onUnflag,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("unflag_button_${question.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = stringResource(R.string.action_unflag_question),
                        tint = WarningAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = question.prompt,
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkPrimary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = InkSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = SurfaceMuted,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (answerSummary.isNotBlank()) {
                            Text(
                                text = "${stringResource(R.string.flagged_answer_label)} $answerSummary",
                                style = MaterialTheme.typography.labelLarge,
                                color = CorrectGreen
                            )
                        }
                        if (question.explanation.isNotBlank()) {
                            Text(
                                text = question.explanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyFlaggedCard() {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = SurfaceWhite,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("flagged_empty_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 32.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(WarningAmberBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Flag,
                    contentDescription = null,
                    tint = WarningAmber,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = stringResource(R.string.flagged_empty_title),
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary
            )
            Text(
                text = stringResource(R.string.flagged_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
