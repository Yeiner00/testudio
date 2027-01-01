package io.github.yeiner00.testudio.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.QuestionMark
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import android.view.HapticFeedbackConstants
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.text
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.yeiner00.testudio.R
import io.github.yeiner00.testudio.data.model.EvaluationResult
import io.github.yeiner00.testudio.data.model.QuestionPayload
import io.github.yeiner00.testudio.data.model.QuestionType
import io.github.yeiner00.testudio.data.model.UserAnswer
import io.github.yeiner00.testudio.ui.components.MatchingInput
import io.github.yeiner00.testudio.ui.components.MultipleChoiceInput
import io.github.yeiner00.testudio.ui.components.SingleChoiceInput
import io.github.yeiner00.testudio.ui.components.TrueFalseInput
import io.github.yeiner00.testudio.ui.components.UnitIntroText
import io.github.yeiner00.testudio.ui.theme.BackgroundPaper
import io.github.yeiner00.testudio.ui.theme.CorrectGreen
import io.github.yeiner00.testudio.ui.theme.HairlineBorder
import io.github.yeiner00.testudio.ui.theme.HairlineBorderStrong
import io.github.yeiner00.testudio.ui.theme.InkPrimary
import io.github.yeiner00.testudio.ui.theme.InkSecondary
import io.github.yeiner00.testudio.ui.theme.JetBrainsMonoFamily
import io.github.yeiner00.testudio.ui.theme.SurfaceElevated
import io.github.yeiner00.testudio.ui.theme.SurfaceMuted
import io.github.yeiner00.testudio.ui.theme.SurfaceWhite
import io.github.yeiner00.testudio.ui.theme.WarningAmber
import io.github.yeiner00.testudio.ui.theme.WarningAmberBg
import io.github.yeiner00.testudio.ui.theme.WarningAmberBorder
import io.github.yeiner00.testudio.ui.theme.WrongRed

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizSessionScreen(
    viewModel: QuizSessionViewModel,
    onExitToHome: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val view = LocalView.current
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

    Scaffold(
        containerColor = BackgroundPaper,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            // Short windows (phone in landscape) get one row instead of two, so the question
            // keeps most of the height.
            val compactHeight = LocalWindowInfo.current.containerDpSize.height < 480.dp
            val titleRow: @Composable (Modifier) -> Unit = { rowModifier ->
                Row(
                    modifier = rowModifier,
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
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_exit),
                            tint = InkPrimary
                        )
                    }

                    Text(
                        text = uiState.deckTitle.ifBlank { stringResource(R.string.flagged_category_title) },
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    )
                }
            }
            val progressRow: @Composable (Modifier) -> Unit = { rowModifier ->
                Row(
                    modifier = rowModifier,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            viewModel.previousQuestion()
                        },
                        enabled = uiState.canGoPrevious,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("previous_question_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_previous_question),
                            tint = if (uiState.canGoPrevious) InkPrimary else InkSecondary.copy(alpha = 0.35f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // An intro or the retry-round screen is not a question: the counter names it
                    // and the bar shows only what has been answered so far.
                    val interstitialNow = uiState.activeInterstitial
                    val counterIsNumber = interstitialNow == null
                    val counterText = when (interstitialNow) {
                        is SessionInterstitial.UnitIntro -> stringResource(R.string.quiz_counter_intro)
                        is SessionInterstitial.RetryRound -> stringResource(R.string.quiz_counter_retry)
                        null -> "${uiState.currentIndex + 1}/${uiState.totalCount}"
                    }
                    val progressLabel = when (interstitialNow) {
                        is SessionInterstitial.UnitIntro -> stringResource(R.string.a11y_quiz_progress_intro)
                        is SessionInterstitial.RetryRound -> stringResource(R.string.a11y_quiz_progress_retry)
                        null -> stringResource(
                            R.string.a11y_quiz_progress,
                            uiState.currentIndex + 1,
                            uiState.totalCount
                        )
                    }
                    SegmentedQuizProgressBar(
                        totalSegments = uiState.totalCount,
                        activeSegments = if (counterIsNumber) uiState.currentIndex + 1 else uiState.currentIndex,
                        modifier = Modifier
                            .weight(1f)
                            // Decorative: the counter next to it announces the position.
                            .clearAndSetSemantics { }
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = counterText,
                        style = if (counterIsNumber) {
                            MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily)
                        } else {
                            MaterialTheme.typography.labelLarge
                        },
                        color = InkSecondary,
                        modifier = Modifier
                            // Read as "Pregunta 3 de 10" instead of "3 barra 10".
                            .semantics { contentDescription = progressLabel }
                            .testTag("quiz_progress_counter")
                    )

                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            viewModel.forwardQuestion()
                        },
                        enabled = uiState.canGoForward,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("forward_question_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = stringResource(R.string.action_forward_question),
                            tint = if (uiState.canGoForward) InkPrimary else InkSecondary.copy(alpha = 0.35f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = if (compactHeight) 2.dp else 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (compactHeight) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 960.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        titleRow(Modifier.weight(0.42f))
                        progressRow(Modifier.weight(0.58f))
                    }
                } else {
                    titleRow(Modifier.widthIn(max = 640.dp).fillMaxWidth())
                    Spacer(modifier = Modifier.height(4.dp))
                    progressRow(Modifier.widthIn(max = 640.dp).fillMaxWidth())
                }
            }
        },
        bottomBar = {
            val canSubmit = viewModel.canSubmitCurrent()
            val showEvaluatedOrReviewBar = evaluation != null || uiState.isReviewingAnswered
            val interstitial = uiState.activeInterstitial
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
                    if (interstitial != null) {
                        Button(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                viewModel.dismissInterstitial()
                            },
                            shapes = quizButtonShapes(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = InkPrimary,
                                contentColor = BackgroundPaper
                            ),
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("start_interstitial_button")
                        ) {
                            Text(
                                text = stringResource(
                                    if (interstitial is SessionInterstitial.RetryRound) {
                                        R.string.action_start_retry
                                    } else {
                                        R.string.action_start_unit
                                    }
                                ),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    } else if (!showEvaluatedOrReviewBar) {
                        Row(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DontKnowButton(
                                enabled = !uiState.isSubmitting,
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                    viewModel.markDontKnow()
                                }
                            )

                            OutlinedButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                    viewModel.revealAnswer()
                                },
                                enabled = canSubmit,
                                shapes = quizButtonShapes(),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (canSubmit) HairlineBorderStrong else HairlineBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 52.dp)
                                    .testTag("show_answer_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.action_show_answer),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (canSubmit) InkPrimary else InkSecondary.copy(alpha = 0.45f)
                                )
                            }

                            Button(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                    viewModel.continueWithoutFeedback()
                                },
                                enabled = canSubmit,
                                shapes = quizButtonShapes(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = InkPrimary,
                                    contentColor = BackgroundPaper
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 52.dp)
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
                        val canRevealReviewed = uiState.isReviewingAnswered && evaluation == null
                        Row(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (canRevealReviewed) {
                                OutlinedButton(
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                        viewModel.revealReviewedAnswer()
                                    },
                                    shapes = quizButtonShapes(),
                                    border = BorderStroke(1.dp, HairlineBorderStrong),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .heightIn(min = 52.dp)
                                        .testTag("reveal_reviewed_answer_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_reveal_reviewed_answer),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = InkPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                    viewModel.nextQuestion()
                                },
                                shapes = quizButtonShapes(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = InkPrimary,
                                    contentColor = BackgroundPaper
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 52.dp)
                                    .testTag("next_question_button")
                            ) {
                                Text(
                                    text = stringResource(
                                        when {
                                            uiState.nextStartsRetryRound -> R.string.action_start_retry_round
                                            isLast -> R.string.action_finish_quiz
                                            else -> R.string.action_next_question
                                        }
                                    ),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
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
            val interstitial = uiState.activeInterstitial
            if (interstitial != null) {
                SessionInterstitialContent(
                    interstitial = interstitial,
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxSize()
                )
            } else {
                val motion = MaterialTheme.motionScheme
                AnimatedContent(
                    targetState = uiState.currentIndex to question.id,
                    transitionSpec = {
                        val goingForward = targetState.first >= initialState.first
                        val inOffset: (Int) -> Int = { width -> if (goingForward) width / 12 else -width / 12 }
                        val outOffset: (Int) -> Int = { width -> if (goingForward) -width / 12 else width / 12 }
                        (slideInHorizontally(motion.defaultSpatialSpec(), inOffset) +
                            fadeIn(motion.defaultEffectsSpec()))
                            .togetherWith(
                                slideOutHorizontally(motion.fastSpatialSpec(), outOffset) +
                                    fadeOut(motion.fastEffectsSpec())
                            )
                    },
                    label = "question_card_transition",
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxSize()
                ) { (targetSlot, _) ->
                    val isActiveSlot = targetSlot == uiState.currentIndex
                    val slotQuestion = if (isActiveSlot) {
                        question
                    } else {
                        uiState.questions.getOrNull(targetSlot) ?: return@AnimatedContent
                    }
                    val slotRecord = uiState.recordForSlot(targetSlot)
                    val slotAnswer = if (isActiveSlot) uiState.currentAnswer else slotRecord?.userAnswer
                    val slotEvaluation = if (isActiveSlot) {
                        evaluation
                    } else {
                        slotRecord?.takeIf { it.revealed }?.evaluation
                    }
                    val slotLocked = if (isActiveSlot) {
                        uiState.isReviewingAnswered || evaluation != null
                    } else {
                        slotRecord != null
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 12.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val typeBadgeText = if (slotQuestion.payload is QuestionPayload.MultipleChoice) {
                                stringResource(
                                    R.string.type_multiple_with_count,
                                    slotQuestion.payload.correctIndices.size
                                )
                            } else {
                                stringResource(slotQuestion.type.labelRes)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SurfaceMuted
                            ) {
                                Text(
                                    text = typeBadgeText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }

                            val unitName = slotQuestion.unit.trim()
                            if (unitName.isNotEmpty()) {
                                val unitLabel = stringResource(R.string.a11y_unit_badge, unitName)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SurfaceMuted
                                ) {
                                    Text(
                                        text = unitName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                            .widthIn(max = 220.dp)
                                            .semantics { contentDescription = unitLabel }
                                    )
                                }
                            }

                            if (targetSlot >= uiState.firstPassCount) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = WarningAmberBg,
                                    border = BorderStroke(1.dp, WarningAmberBorder)
                                ) {
                                    Text(
                                        text = stringResource(R.string.badge_retry),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = WarningAmber,
                                        modifier = Modifier
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                            .testTag("retry_badge")
                                    )
                                }
                            }

                            if (slotLocked && slotEvaluation == null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SurfaceMuted,
                                    border = BorderStroke(1.dp, HairlineBorder)
                                ) {
                                    Text(
                                        text = stringResource(R.string.badge_review_readonly),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        val flagLabel = stringResource(R.string.action_flag_question)
                        val annotatedPrompt = remember(slotQuestion.prompt) {
                            buildAnnotatedString {
                                appendInlineContent("flag", "[flag]")
                                append(slotQuestion.prompt)
                            }
                        }
                        val inlineFlagContent = mapOf(
                            "flag" to InlineTextContent(
                                Placeholder(
                                    width = 40.sp,
                                    height = 28.sp,
                                    placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                                )
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (slotQuestion.isFlagged) WarningAmberBg else SurfaceMuted,
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (slotQuestion.isFlagged) WarningAmberBorder else HairlineBorder
                                        ),
                                        modifier = Modifier.size(width = 32.dp, height = 28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (slotQuestion.isFlagged) Icons.Rounded.Flag else Icons.Outlined.Flag,
                                                contentDescription = null,
                                                tint = if (slotQuestion.isFlagged) WarningAmber else InkSecondary,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 11.dp, end = 20.dp)
                        ) {
                            Text(
                                text = annotatedPrompt,
                                inlineContent = inlineFlagContent,
                                style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 28.sp),
                                color = InkPrimary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 9.dp, top = 9.dp)
                                    // Without this TalkBack reads the inline flag placeholder text.
                                    .clearAndSetSemantics {
                                        text = AnnotatedString(slotQuestion.prompt)
                                        heading()
                                    }
                            )

                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .toggleable(
                                        value = slotQuestion.isFlagged,
                                        role = Role.Checkbox,
                                        onValueChange = {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            viewModel.toggleFlagCurrent()
                                        }
                                    )
                                    .semantics { contentDescription = flagLabel }
                                    .testTag("quiz_flag_button")
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {

                            when (val payload = slotQuestion.payload) {
                                is QuestionPayload.SingleChoice -> {
                                    val selected = (slotAnswer as? UserAnswer.SingleChoice)?.selectedIndex
                                    SingleChoiceInput(
                                        payload = payload,
                                        selectedIndex = selected,
                                        isEvaluated = slotEvaluation != null,
                                        isLocked = slotLocked,
                                        displayOrder = uiState.optionOrderBySlot[targetSlot]
                                            ?: payload.options.indices.toList(),
                                        onSelect = { viewModel.selectSingleChoice(it) }
                                    )
                                }

                                is QuestionPayload.TrueFalse -> {
                                    val selected = (slotAnswer as? UserAnswer.TrueFalse)?.selectedAnswer
                                    TrueFalseInput(
                                        payload = payload,
                                        selectedAnswer = selected,
                                        isEvaluated = slotEvaluation != null,
                                        isLocked = slotLocked,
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
                                        isLocked = slotLocked,
                                        displayOrder = uiState.optionOrderBySlot[targetSlot]
                                            ?: payload.options.indices.toList(),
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
                                        isLocked = slotLocked,
                                        onPairChange = { left, right -> viewModel.updateMatchingPair(left, right) }
                                    )
                                }
                            }

                            // Polite live region: TalkBack announces the verdict when it appears.
                            Column(modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                                AnimatedVisibility(
                                    visible = slotEvaluation != null,
                                    enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec())
                                ) {
                                    slotEvaluation?.let { eval ->
                                        EvaluationFeedbackBox(
                                            evaluation = eval,
                                            isDontKnow = slotAnswer is UserAnswer.DontKnow,
                                            announceCorrectAnswer = slotQuestion.payload !is QuestionPayload.Matching
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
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

/**
 * Shown before a slot instead of its question: the introduction of a unit seen for the first
 * time (an advance organizer of its key ideas), or the start of the retry round.
 */
@Composable
private fun SessionInterstitialContent(
    interstitial: SessionInterstitial,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp)
            .testTag("session_interstitial"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val eyebrow: String
        val title: String
        when (interstitial) {
            is SessionInterstitial.UnitIntro -> {
                eyebrow = stringResource(R.string.quiz_unit_intro_eyebrow)
                title = interstitial.unit
            }
            is SessionInterstitial.RetryRound -> {
                eyebrow = stringResource(R.string.quiz_retry_eyebrow)
                title = stringResource(R.string.quiz_retry_title)
            }
        }
        Text(
            text = eyebrow,
            style = MaterialTheme.typography.labelLarge,
            color = InkSecondary
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 30.sp),
            color = InkPrimary,
            modifier = Modifier.semantics { heading() }
        )
        Surface(
            shape = MaterialTheme.shapes.large,
            color = SurfaceWhite,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.padding(20.dp)) {
                when (interstitial) {
                    is SessionInterstitial.UnitIntro -> UnitIntroText(intro = interstitial.intro)
                    is SessionInterstitial.RetryRound -> Text(
                        text = pluralStringResource(
                            R.plurals.quiz_retry_body,
                            interstitial.questionCount,
                            interstitial.questionCount
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = InkPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun SegmentedQuizProgressBar(
    totalSegments: Int,
    activeSegments: Int,
    modifier: Modifier = Modifier
) {
    val safeTotal = totalSegments.coerceAtLeast(1)
    val clampedActive = activeSegments.coerceIn(0, safeTotal)
    val animatedActive by animateFloatAsState(
        targetValue = clampedActive.toFloat(),
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "segmented_quiz_progress"
    )
    val filledColor = InkPrimary
    val unfilledColor = SurfaceElevated

    Canvas(
        modifier = modifier
            .height(6.dp)
            .testTag("quiz_segmented_progress_bar")
    ) {
        val desiredGapPx = when {
            safeTotal <= 10 -> 5.dp.toPx()
            safeTotal <= 20 -> 3.5.dp.toPx()
            safeTotal <= 35 -> 2.dp.toPx()
            else -> 1.dp.toPx()
        }
        val maxSafeGapPx = if (safeTotal > 1) {
            (size.width / safeTotal) * 0.35f
        } else {
            0f
        }
        val gapPx = minOf(desiredGapPx, maxSafeGapPx)
        val totalGapWidth = gapPx * (safeTotal - 1)
        val segmentWidth = ((size.width - totalGapWidth) / safeTotal).coerceAtLeast(1f)
        val cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)

        for (index in 0 until safeTotal) {
            val left = index * (segmentWidth + gapPx)
            val fillFraction = (animatedActive - index).coerceIn(0f, 1f)
            val segmentColor = lerp(unfilledColor, filledColor, fillFraction)
            drawRoundRect(
                color = segmentColor,
                topLeft = Offset(left, 0f),
                size = Size(segmentWidth, size.height),
                cornerRadius = cornerRadius
            )
        }
    }
}

/**
 * Neutral learning card shown once an answer is revealed. The options above already show what
 * was right or wrong, so this card focuses on the explanation; the verdict is only a small tag.
 */
@Composable
private fun EvaluationFeedbackBox(
    evaluation: EvaluationResult,
    isDontKnow: Boolean,
    announceCorrectAnswer: Boolean
) {
    val (statusText, statusColor) = when {
        isDontKnow -> stringResource(R.string.feedback_status_dont_know) to WarningAmber
        evaluation.isCorrect -> stringResource(R.string.feedback_status_correct) to CorrectGreen
        else -> stringResource(R.string.feedback_status_wrong) to WrongRed
    }
    // The options above already show the right answer, so it is only spoken here: TalkBack
    // announces this card on its own when it appears.
    val spokenStatus = if (announceCorrectAnswer && !evaluation.isCorrect && evaluation.correctSummary.isNotBlank()) {
        stringResource(R.string.a11y_feedback_with_answer, statusText, evaluation.correctSummary)
    } else {
        statusText
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = SurfaceWhite,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(if (evaluation.isCorrect) "feedback_correct_box" else "feedback_wrong_explanation_box")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = InkSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.feedback_explanation_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = InkSecondary,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(statusColor)
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor,
                        modifier = Modifier.semantics { contentDescription = spokenStatus }
                    )
                }
            }

            if (evaluation.explanation.isNotBlank()) {
                Text(
                    text = evaluation.explanation,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                    color = InkPrimary
                )
            }
        }
    }
}

/** Third quiz action: admit not knowing instead of guessing. */
@Composable
private fun DontKnowButton(
    enabled: Boolean,
    onClick: () -> Unit
) {
    val description = stringResource(R.string.action_dont_know_description)
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shapes = quizButtonShapes(),
        border = BorderStroke(1.dp, HairlineBorderStrong),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .fillMaxHeight()
            .sizeIn(minWidth = 52.dp, minHeight = 52.dp)
            .semantics { contentDescription = description }
            .testTag("dont_know_button")
    ) {
        // Plain "?" glyph: the 🤷 emoji rendered differently per OEM and clashed with the mono UI.
        // No tint: inherits the button's content colour, including its disabled state.
        Icon(
            imageVector = Icons.Rounded.QuestionMark,
            contentDescription = null,
            modifier = Modifier.size(24.dp)
        )
    }
}

/**
 * Material 3 Expressive press feedback for the quiz action buttons: the corners tighten while the
 * button is held and spring back on release (animated by the theme's expressive motion scheme).
 */
@Composable
private fun quizButtonShapes(): ButtonShapes = ButtonDefaults.shapes(
    shape = MaterialTheme.shapes.medium,
    pressedShape = RoundedCornerShape(6.dp)
)
