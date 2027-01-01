package io.github.yeiner00.testudio.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.yeiner00.testudio.R
import io.github.yeiner00.testudio.ui.theme.BackgroundPaper
import io.github.yeiner00.testudio.ui.theme.CorrectGreen
import io.github.yeiner00.testudio.ui.theme.CorrectGreenBg
import io.github.yeiner00.testudio.ui.theme.CorrectGreenBorder
import io.github.yeiner00.testudio.ui.theme.HairlineBorder
import io.github.yeiner00.testudio.ui.theme.InkPrimary
import io.github.yeiner00.testudio.ui.theme.InkSecondary
import io.github.yeiner00.testudio.ui.theme.JetBrainsMonoFamily
import io.github.yeiner00.testudio.ui.theme.SurfaceMuted
import io.github.yeiner00.testudio.ui.theme.SurfaceWhite
import io.github.yeiner00.testudio.ui.theme.WrongRed
import io.github.yeiner00.testudio.ui.theme.WrongRedBg
import io.github.yeiner00.testudio.ui.theme.WrongRedBorder

@Composable
fun QuizSummaryScreen(
    uiState: QuizSessionUiState,
    onRepeatQuiz: () -> Unit,
    onFinish: () -> Unit
) {
    var animateGauge by remember { mutableStateOf(false) }
    var showDetails by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { animateGauge = true }

    // The grade counts first attempts only; the retry round is shown apart.
    val targetFraction = if (uiState.firstPassAnsweredCount == 0) 0f else {
        uiState.correctCount.toFloat() / uiState.firstPassAnsweredCount.toFloat()
    }
    val recoveredIds = uiState.recoveredQuestionIds
    val sweepFraction by animateFloatAsState(
        targetValue = if (animateGauge) targetFraction else 0f,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "accuracy_gauge"
    )

    Scaffold(
        containerColor = BackgroundPaper,
        contentWindowInsets = WindowInsets.safeDrawing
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
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text(
                        text = stringResource(R.string.summary_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkPrimary
                    )
                }

                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(148.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val arcColor = when {
                                    uiState.accuracyPercent >= 75 -> CorrectGreen
                                    uiState.accuracyPercent >= 45 -> InkPrimary
                                    else -> WrongRed
                                }
                                val trackColor = SurfaceMuted
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                                    drawArc(
                                        color = trackColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = stroke
                                    )
                                    drawArc(
                                        color = arcColor,
                                        startAngle = -90f,
                                        // The spring can overshoot its target: never draw past a full circle.
                                        sweepAngle = 360f * sweepFraction.coerceIn(0f, 1f),
                                        useCenter = false,
                                        style = stroke
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${uiState.accuracyPercent}%",
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontFamily = JetBrainsMonoFamily
                                        ),
                                        color = InkPrimary,
                                        modifier = Modifier.testTag("summary_accuracy_text")
                                    )
                                    Text(
                                        text = stringResource(R.string.summary_accuracy_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkSecondary
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = CorrectGreenBg,
                                    border = BorderStroke(1.dp, CorrectGreenBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = uiState.correctCount.toString(),
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontFamily = JetBrainsMonoFamily
                                            ),
                                            color = CorrectGreen
                                        )
                                        Text(
                                            text = stringResource(R.string.summary_correct_count),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CorrectGreen
                                        )
                                    }
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = WrongRedBg,
                                    border = BorderStroke(1.dp, WrongRedBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = uiState.wrongCount.toString(),
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontFamily = JetBrainsMonoFamily
                                            ),
                                            color = WrongRed
                                        )
                                        Text(
                                            text = stringResource(R.string.summary_wrong_count),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = WrongRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (uiState.hasRetryRound) {
                    item(key = "retry_result") {
                        val retried = uiState.totalCount - uiState.firstPassCount
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("summary_retry_result")
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.summary_retry_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPrimary
                                )
                                Text(
                                    text = stringResource(R.string.summary_retry_result, recoveredIds.size, retried),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkSecondary
                                )
                            }
                        }
                    }
                }

                if (uiState.missedRecords.isEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = CorrectGreenBg,
                            border = BorderStroke(1.dp, CorrectGreenBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = CorrectGreen,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = stringResource(R.string.summary_perfect_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CorrectGreen
                                    )
                                    Text(
                                        text = stringResource(R.string.summary_perfect_body),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkSecondary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item(key = "toggle_details_button") {
                        OutlinedButton(
                            onClick = { showDetails = !showDetails },
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("view_details_button")
                        ) {
                            Text(
                                text = stringResource(
                                    if (showDetails) R.string.action_hide_details else R.string.action_view_details
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = InkPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (showDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = InkPrimary
                            )
                        }
                    }

                    if (showDetails) {
                        items(uiState.missedRecords, key = { it.question.id }) { record ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = record.question.prompt,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkPrimary
                                    )
                                    if (record.question.id in recoveredIds) {
                                        Text(
                                            text = stringResource(R.string.summary_recovered_badge),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CorrectGreen
                                        )
                                    }
                                    Text(
                                        text = stringResource(
                                            R.string.matching_correct_pair,
                                            record.evaluation.correctSummary
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CorrectGreen
                                    )
                                    if (record.evaluation.explanation.isNotBlank()) {
                                        Text(
                                            text = record.evaluation.explanation,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onRepeatQuiz,
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = InkPrimary,
                                contentColor = BackgroundPaper
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("repeat_quiz_button")
                        ) {
                            Text(
                                text = stringResource(R.string.action_repeat_quiz),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        OutlinedButton(
                            onClick = onFinish,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, InkPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("finish_summary_button")
                        ) {
                            Text(
                                text = stringResource(R.string.action_finish_summary),
                                style = MaterialTheme.typography.labelLarge,
                                color = InkPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}
