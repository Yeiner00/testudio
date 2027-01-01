package io.github.yeiner00.testudio.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.yeiner00.testudio.R
import io.github.yeiner00.testudio.domain.UnitProgress
import io.github.yeiner00.testudio.ui.components.UnitIntroText
import io.github.yeiner00.testudio.ui.theme.BackgroundPaper
import io.github.yeiner00.testudio.ui.theme.CorrectGreen
import io.github.yeiner00.testudio.ui.theme.CorrectGreenBg
import io.github.yeiner00.testudio.ui.theme.HairlineBorder
import io.github.yeiner00.testudio.ui.theme.InkPrimary
import io.github.yeiner00.testudio.ui.theme.InkSecondary
import io.github.yeiner00.testudio.ui.theme.JetBrainsMonoFamily
import io.github.yeiner00.testudio.ui.theme.SurfaceMuted
import io.github.yeiner00.testudio.ui.theme.SurfaceWhite
import io.github.yeiner00.testudio.ui.theme.WrongRed
import io.github.yeiner00.testudio.ui.theme.WrongRedBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeckDetailsScreen(
    viewModel: DeckDetailsViewModel,
    onBack: () -> Unit
) {
    val details by viewModel.uiState.collectAsStateWithLifecycle()
    var introUnit by remember { mutableStateOf<UnitProgress?>(null) }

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
                            .testTag("details_back_button")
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
                        text = details.deckTitle.ifBlank { stringResource(R.string.details_title) },
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Average grade summary card
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.details_average_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = InkSecondary
                            )
                            Text(
                                text = details.averagePercent?.let { "$it%" } ?: "—",
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = JetBrainsMonoFamily
                                ),
                                color = InkPrimary,
                                modifier = Modifier.testTag("details_average_score")
                            )
                            Text(
                                text = if (details.attemptCount > 0) {
                                    pluralStringResource(
                                        R.plurals.details_attempts_count,
                                        details.attemptCount,
                                        details.attemptCount
                                    )
                                } else {
                                    stringResource(R.string.details_no_attempts)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary
                            )
                        }
                    }
                }

                // Course map: units in teaching order with their progress
                val courseMap = details.courseMap
                if (!courseMap.isEmpty) {
                    item(key = "course_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.details_course_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = InkPrimary,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = stringResource(
                                    when {
                                        courseMap.currentPosition == null -> R.string.details_course_done
                                        courseMap.hasIntros -> R.string.details_course_hint_intros
                                        else -> R.string.details_course_hint
                                    }
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary
                            )
                        }
                    }
                    items(courseMap.units, key = { "unit_${it.position}" }) { unit ->
                        CourseUnitRow(
                            unit = unit,
                            isCurrent = unit.position == courseMap.currentPosition,
                            onOpenIntro = { introUnit = unit }
                        )
                    }
                }

                // Most failed section header
                item {
                    Text(
                        text = stringResource(R.string.details_most_failed_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                }

                if (details.mostFailedQuestions.isEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("details_not_enough_data_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Insights,
                                        contentDescription = null,
                                        tint = InkSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.details_not_enough_data),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkPrimary
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.details_not_enough_data_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkSecondary
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(details.mostFailedQuestions, key = { _, q -> q.id }) { index, question ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("most_failed_item_$index")
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (index == 0) WrongRedBg else SurfaceMuted),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFamily
                                        ),
                                        color = if (index == 0) WrongRed else InkPrimary
                                    )
                                }

                                Text(
                                    text = question.prompt,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = InkPrimary,
                                    modifier = Modifier.weight(1f)
                                )

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = WrongRedBg
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.details_fail_ratio,
                                            question.wrongCount,
                                            question.totalAttempts
                                        ),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFamily
                                        ),
                                        color = WrongRed,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    introUnit?.let { unit ->
        AlertDialog(
            onDismissRequest = { introUnit = null },
            containerColor = SurfaceWhite,
            title = {
                Text(
                    text = unit.name.ifBlank { stringResource(R.string.details_unit_unnamed) },
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    UnitIntroText(intro = unit.intro)
                }
            },
            confirmButton = {
                TextButton(onClick = { introUnit = null }) {
                    Text(text = stringResource(R.string.action_close), color = InkPrimary)
                }
            }
        )
    }
}

@Composable
private fun CourseUnitRow(
    unit: UnitProgress,
    isCurrent: Boolean,
    onOpenIntro: () -> Unit
) {
    val name = unit.name.ifBlank { stringResource(R.string.details_unit_unnamed) }
    val hasIntro = unit.intro.isNotBlank()
    val isComplete = unit.total > 0 && unit.learned == unit.total
    val fraction = if (unit.total == 0) 0f else unit.learned.toFloat() / unit.total.toFloat()
    val shape = MaterialTheme.shapes.medium
    val readIntroLabel = stringResource(R.string.action_read_unit_intro)
    val learnedLabel = stringResource(R.string.details_unit_learned, unit.learned, unit.total)

    val levelNames = mapOf(
        1 to stringResource(R.string.level_name_1),
        2 to stringResource(R.string.level_name_2),
        3 to stringResource(R.string.level_name_3)
    )
    val levelParts = unit.levels.map { level ->
        stringResource(
            R.string.details_level_progress,
            levelNames[level.level] ?: level.level.toString(),
            level.learned,
            level.total
        )
    }
    val reinforcePart = if (unit.toReinforce > 0) {
        pluralStringResource(R.plurals.details_unit_reinforce, unit.toReinforce, unit.toReinforce)
    } else null
    val detailLine = (levelParts + listOfNotNull(reinforcePart)).joinToString(" · ")

    Surface(
        shape = shape,
        color = SurfaceWhite,
        border = BorderStroke(if (isCurrent) 1.5.dp else 1.dp, if (isCurrent) InkPrimary else HairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (hasIntro) {
                    Modifier.clickable(onClickLabel = readIntroLabel, role = Role.Button, onClick = onOpenIntro)
                } else {
                    Modifier.semantics(mergeDescendants = true) {}
                }
            )
            .testTag("course_unit_${unit.position}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isComplete -> CorrectGreenBg
                                isCurrent -> InkPrimary
                                else -> SurfaceMuted
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isComplete) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = CorrectGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = unit.position.toString(),
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                            color = if (isCurrent) BackgroundPaper else InkPrimary
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary
                    )
                    if (isCurrent) {
                        Text(
                            text = stringResource(R.string.details_course_current),
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary
                        )
                    }
                }
                // Only the figures: with the word "aprendidas" here, unit names broke mid-word.
                Text(
                    text = "${unit.learned}/${unit.total}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                    color = InkSecondary,
                    modifier = Modifier.semantics { contentDescription = learnedLabel }
                )
                if (hasIntro) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        tint = InkSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(SurfaceMuted)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .background(if (isComplete) CorrectGreen else InkPrimary)
                )
            }
            Text(
                text = detailLine,
                style = MaterialTheme.typography.labelMedium,
                color = InkSecondary
            )
        }
    }
}
