package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.EvaluationResult
import com.example.data.model.QuestionPayload
import com.example.data.model.QuestionType
import com.example.data.model.UserAnswer
import com.example.ui.components.MatchingInput
import com.example.ui.components.MultipleChoiceInput
import com.example.ui.components.SingleChoiceInput
import com.example.ui.components.TrueFalseInput
import com.example.ui.theme.BackgroundPaper
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CobaltSoft
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenBg
import com.example.ui.theme.CorrectGreenBorder
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineBorderStrong
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.WrongRed
import com.example.ui.theme.WrongRedBg
import com.example.ui.theme.WrongRedBorder

@Composable
fun QuizSessionScreen(
    viewModel: QuizSessionViewModel,
    onExitToHome: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showExitConfirm by remember { mutableStateOf(false) }

    BackHandler {
        if (uiState.isCompleted || uiState.records.isEmpty()) {
            onExitToHome()
        } else {
            showExitConfirm = true
        }
    }

    if (uiState.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundPaper),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = InkPrimary)
        }
        return
    }

    if (uiState.isCompleted) {
        QuizSummaryScreen(
            uiState = uiState,
            onRepeatQuiz = { viewModel.repeatQuiz() },
            onFinish = onExitToHome
        )
        return
    }

    val question = uiState.currentQuestion ?: return
    val evaluation = uiState.currentEvaluation
    val progressTarget = if (uiState.totalCount > 0) {
        (uiState.currentIndex + if (evaluation != null) 1 else 0).toFloat() / uiState.totalCount.toFloat()
    } else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "quiz_progress"
    )

    Scaffold(
        containerColor = BackgroundPaper,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (uiState.records.isEmpty()) onExitToHome() else showExitConfirm = true
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("quiz_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_exit),
                            tint = InkPrimary
                        )
                    }

                    Text(
                        text = uiState.deckTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = "${uiState.currentIndex + 1}/${uiState.totalCount}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                        color = InkSecondary,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = InkPrimary,
                    trackColor = SurfaceMuted,
                    modifier = Modifier
                        .widthIn(max = 608.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
        },
        bottomBar = {
            val canSubmit = viewModel.canSubmitCurrent()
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
                    if (evaluation == null) {
                        Row(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.revealAnswer() },
                                enabled = canSubmit,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (canSubmit) HairlineBorderStrong else HairlineBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("show_answer_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.action_show_answer),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (canSubmit) InkPrimary else InkSecondary.copy(alpha = 0.45f)
                                )
                            }

                            Button(
                                onClick = { viewModel.continueWithoutFeedback() },
                                enabled = canSubmit,
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = InkPrimary,
                                    contentColor = BackgroundPaper
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("continue_blind_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.action_next_question),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    } else {
                        val isLast = uiState.currentIndex >= uiState.totalCount - 1
                        Button(
                            onClick = { viewModel.nextQuestion() },
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = InkPrimary,
                                contentColor = BackgroundPaper
                            ),
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("next_question_button")
                        ) {
                            Text(
                                text = stringResource(
                                    if (isLast) R.string.action_finish_quiz else R.string.action_next_question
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
            AnimatedContent(
                targetState = question.id,
                transitionSpec = {
                    (slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 12 } +
                        fadeIn(tween(260, easing = FastOutSlowInEasing)))
                        .togetherWith(
                            slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 12 } +
                                fadeOut(tween(200, easing = FastOutSlowInEasing))
                        )
                },
                label = "question_card_transition",
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
            ) { targetQuestionId ->
                val isActiveSlot = targetQuestionId == question.id
                val slotQuestion = if (isActiveSlot) {
                    question
                } else {
                    remember(targetQuestionId, uiState.questions) {
                        uiState.questions.firstOrNull { it.id == targetQuestionId }
                    } ?: return@AnimatedContent
                }
                val slotIndex = if (isActiveSlot) {
                    uiState.currentIndex
                } else {
                    remember(targetQuestionId, uiState.questions) {
                        uiState.questions.indexOfFirst { it.id == targetQuestionId }.coerceAtLeast(0)
                    }
                }
                val slotRecord = if (!isActiveSlot) {
                    uiState.records.lastOrNull { it.question.id == targetQuestionId }
                } else null
                val slotAnswer = if (isActiveSlot) uiState.currentAnswer else slotRecord?.userAnswer
                val slotEvaluation = if (isActiveSlot) {
                    evaluation
                } else {
                    slotRecord?.takeIf { it.revealed }?.evaluation
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SurfaceMuted
                        ) {
                            Text(
                                text = stringResource(slotQuestion.type.labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                color = InkSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        if (slotQuestion.payload is QuestionPayload.MultipleChoice) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CobaltSoft
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.multiple_choice_select_count,
                                        slotQuestion.payload.correctIndices.size
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CobaltAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "${slotIndex + 1}. ${slotQuestion.prompt}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = InkPrimary
                    )

                    when (val payload = slotQuestion.payload) {
                        is QuestionPayload.SingleChoice -> {
                            val selected = (slotAnswer as? UserAnswer.SingleChoice)?.selectedIndex
                            SingleChoiceInput(
                                payload = payload,
                                selectedIndex = selected,
                                isEvaluated = slotEvaluation != null,
                                onSelect = { viewModel.selectSingleChoice(it) }
                            )
                        }

                        is QuestionPayload.TrueFalse -> {
                            val selected = (slotAnswer as? UserAnswer.TrueFalse)?.selectedAnswer
                            TrueFalseInput(
                                payload = payload,
                                selectedAnswer = selected,
                                isEvaluated = slotEvaluation != null,
                                onSelect = { viewModel.selectTrueFalse(it) }
                            )
                        }

                        is QuestionPayload.MultipleChoice -> {
                            val selected = (slotAnswer as? UserAnswer.MultipleChoice)?.selectedIndices
                                ?: emptySet()
                            MultipleChoiceInput(
                                payload = payload,
                                selectedIndices = selected,
                                isEvaluated = slotEvaluation != null,
                                onToggle = { viewModel.toggleMultipleChoice(it) }
                            )
                        }

                        is QuestionPayload.Matching -> {
                            val shuffledRight = uiState.shuffledRightIndicesByQuestionId[slotQuestion.id]
                                ?: payload.pairs.indices.toList()
                            MatchingInput(
                                payload = payload,
                                shuffledRightIndices = shuffledRight,
                                currentAnswer = slotAnswer as? UserAnswer.Matching,
                                isEvaluated = slotEvaluation != null,
                                onPairChange = { left, right -> viewModel.updateMatchingPair(left, right) }
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = slotEvaluation != null,
                        enter = fadeIn(tween(durationMillis = 250, easing = FastOutSlowInEasing))
                    ) {
                        slotEvaluation?.let { eval ->
                            EvaluationFeedbackBox(evaluation = eval)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            containerColor = SurfaceWhite,
            title = {
                Text(
                    text = stringResource(R.string.quiz_exit_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.quiz_exit_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitConfirm = false
                        onExitToHome()
                    },
                    modifier = Modifier.testTag("confirm_exit_quiz_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_exit),
                        color = WrongRed
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text(
                        text = stringResource(R.string.action_keep_studying),
                        color = InkPrimary
                    )
                }
            }
        )
    }
}

@Composable
private fun EvaluationFeedbackBox(evaluation: EvaluationResult) {
    if (evaluation.isCorrect) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = CorrectGreenBg,
            border = BorderStroke(1.dp, CorrectGreenBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("feedback_correct_box")
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = CorrectGreen,
                    modifier = Modifier.size(22.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.feedback_correct_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = CorrectGreen
                    )
                    Text(
                        text = stringResource(R.string.feedback_correct_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                }
            }
        }
    } else {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = WrongRedBg,
            border = BorderStroke(1.dp, WrongRedBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("feedback_wrong_explanation_box")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .background(WrongRed)
                )
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.feedback_wrong_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = WrongRed
                    )
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = InkPrimary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Text(
                                text = evaluation.explanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
