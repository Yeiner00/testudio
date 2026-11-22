package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import android.view.HapticFeedbackConstants
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.QuestionPayload
import com.example.data.model.UserAnswer
import com.example.ui.theme.BackgroundPaper
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CobaltBorder
import com.example.ui.theme.CobaltSoft
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenBg
import com.example.ui.theme.CorrectGreenBorder
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.WrongRed
import com.example.ui.theme.WrongRedBg
import com.example.ui.theme.WrongRedBorder

@Composable
fun SingleChoiceInput(
    payload: QuestionPayload.SingleChoice,
    selectedIndex: Int?,
    isEvaluated: Boolean,
    isLocked: Boolean = isEvaluated,
    onSelect: (Int) -> Unit
) {
    val view = LocalView.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        payload.options.forEachIndexed { index, option ->
            val isCorrectOption = index == payload.correctIndex
            val isChosen = index == selectedIndex

            val targetBg = when {
                !isEvaluated && isChosen -> CobaltSoft
                !isEvaluated -> SurfaceWhite
                isCorrectOption -> CorrectGreenBg
                isChosen -> WrongRedBg
                else -> SurfaceWhite
            }
            val targetBorder = when {
                !isEvaluated && isChosen -> CobaltAccent
                !isEvaluated -> HairlineBorder
                isCorrectOption -> CorrectGreenBorder
                isChosen -> WrongRedBorder
                else -> HairlineBorder
            }

            val bg by animateColorAsState(
                targetValue = targetBg,
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                label = "single_bg"
            )
            val border by animateColorAsState(
                targetValue = targetBorder,
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                label = "single_border"
            )
            val contentAlpha = if (isEvaluated && !isCorrectOption && !isChosen) 0.55f else 1f

            val canInteract = !isEvaluated && !isLocked
            Surface(
                onClick = {
                    if (canInteract) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onSelect(index)
                    }
                },
                enabled = canInteract,
                shape = MaterialTheme.shapes.medium,
                color = bg,
                border = BorderStroke(if (isEvaluated && (isCorrectOption || isChosen)) 1.5.dp else 1.dp, border),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(contentAlpha)
                    .minimumInteractiveComponentSize()
                    .testTag("single_option_$index")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val letter = ('A' + index).toString()
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isEvaluated && isCorrectOption -> CorrectGreen
                                    isEvaluated && isChosen -> WrongRed
                                    else -> SurfaceMuted
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = if (isEvaluated && (isCorrectOption || isChosen)) BackgroundPaper else InkPrimary
                        )
                    }

                    Text(
                        text = option,
                        style = MaterialTheme.typography.bodyLarge,
                        color = InkPrimary,
                        modifier = Modifier.weight(1f)
                    )

                    if (isEvaluated && isCorrectOption) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = CorrectGreen,
                            modifier = Modifier.size(22.dp)
                        )
                    } else if (isEvaluated && isChosen) {
                        Icon(
                            imageVector = Icons.Rounded.Cancel,
                            contentDescription = null,
                            tint = WrongRed,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TrueFalseInput(
    payload: QuestionPayload.TrueFalse,
    selectedAnswer: Boolean?,
    isEvaluated: Boolean,
    isLocked: Boolean = isEvaluated,
    onSelect: (Boolean) -> Unit
) {
    val view = LocalView.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val choices = listOf(
            true to stringResource(R.string.label_true),
            false to stringResource(R.string.label_false)
        )
        choices.forEach { (value, label) ->
            val isCorrectChoice = value == payload.correctAnswer
            val isChosen = value == selectedAnswer

            val bg by animateColorAsState(
                targetValue = when {
                    !isEvaluated && isChosen -> CobaltSoft
                    !isEvaluated -> SurfaceWhite
                    isCorrectChoice -> CorrectGreenBg
                    isChosen -> WrongRedBg
                    else -> SurfaceWhite
                },
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                label = "tf_bg"
            )
            val border by animateColorAsState(
                targetValue = when {
                    !isEvaluated && isChosen -> CobaltAccent
                    !isEvaluated -> HairlineBorder
                    isCorrectChoice -> CorrectGreenBorder
                    isChosen -> WrongRedBorder
                    else -> HairlineBorder
                },
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                label = "tf_border"
            )

            val canInteract = !isEvaluated && !isLocked
            Surface(
                onClick = {
                    if (canInteract) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onSelect(value)
                    }
                },
                enabled = canInteract,
                shape = MaterialTheme.shapes.large,
                color = bg,
                border = BorderStroke(if (isEvaluated && (isCorrectChoice || isChosen)) 1.5.dp else 1.dp, border),
                modifier = Modifier
                    .weight(1f)
                    .height(104.dp)
                    .alpha(if (isEvaluated && !isCorrectChoice && !isChosen) 0.5f else 1f)
                    .testTag(if (value) "tf_true_button" else "tf_false_button")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = if (value) Icons.Rounded.Check else Icons.Rounded.Close,
                        contentDescription = label,
                        tint = when {
                            isEvaluated && isCorrectChoice -> CorrectGreen
                            isEvaluated && isChosen -> WrongRed
                            else -> InkPrimary
                        },
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun MultipleChoiceInput(
    payload: QuestionPayload.MultipleChoice,
    selectedIndices: Set<Int>,
    isEvaluated: Boolean,
    isLocked: Boolean = isEvaluated,
    onToggle: (Int) -> Unit
) {
    val view = LocalView.current
    val correctSet = remember(payload) { payload.correctIndices.toSet() }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        payload.options.forEachIndexed { index, option ->
            val isSelected = index in selectedIndices
            val isCorrect = index in correctSet
            val isMissedCorrect = isEvaluated && isCorrect && !isSelected
            val isWrongSelected = isEvaluated && isSelected && !isCorrect
            val isRightSelected = isEvaluated && isSelected && isCorrect

            val targetBg = when {
                !isEvaluated && isSelected -> CobaltSoft
                !isEvaluated -> SurfaceWhite
                isRightSelected -> CorrectGreenBg
                isWrongSelected -> WrongRedBg
                isMissedCorrect -> CorrectGreenBg.copy(alpha = 0.5f)
                else -> SurfaceWhite
            }
            val targetBorder = when {
                !isEvaluated && isSelected -> CobaltAccent
                !isEvaluated -> HairlineBorder
                isRightSelected || isMissedCorrect -> CorrectGreenBorder
                isWrongSelected -> WrongRedBorder
                else -> HairlineBorder
            }

            val bg by animateColorAsState(
                targetValue = targetBg,
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                label = "mc_bg"
            )
            val border by animateColorAsState(
                targetValue = targetBorder,
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                label = "mc_border"
            )

            val canInteract = !isEvaluated && !isLocked
            Surface(
                onClick = {
                    if (canInteract) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onToggle(index)
                    }
                },
                enabled = canInteract,
                shape = MaterialTheme.shapes.medium,
                color = bg,
                border = BorderStroke(if (isSelected || isMissedCorrect) 1.5.dp else 1.dp, border),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isEvaluated && !isSelected && !isCorrect) 0.55f else 1f)
                    .minimumInteractiveComponentSize()
                    .testTag("multi_option_$index")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = when {
                            isRightSelected -> Icons.Rounded.CheckCircle
                            isWrongSelected -> Icons.Rounded.Cancel
                            isMissedCorrect -> Icons.Rounded.ErrorOutline
                            isSelected -> Icons.Rounded.CheckBox
                            else -> Icons.Rounded.CheckBoxOutlineBlank
                        },
                        contentDescription = null,
                        tint = when {
                            isRightSelected || isMissedCorrect -> CorrectGreen
                            isWrongSelected -> WrongRed
                            isSelected -> CobaltAccent
                            else -> InkSecondary
                        },
                        modifier = Modifier.size(22.dp)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodyLarge,
                            color = InkPrimary
                        )
                        if (isMissedCorrect) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.badge_missed_correct),
                                style = MaterialTheme.typography.labelMedium,
                                color = CorrectGreen
                            )
                        } else if (isWrongSelected) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.badge_your_choice),
                                style = MaterialTheme.typography.labelMedium,
                                color = WrongRed
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MatchingInput(
    payload: QuestionPayload.Matching,
    shuffledRightIndices: List<Int>,
    currentAnswer: UserAnswer.Matching?,
    isEvaluated: Boolean,
    isLocked: Boolean = isEvaluated,
    onPairChange: (leftIndex: Int, rightOriginalIndex: Int?) -> Unit
) {
    val view = LocalView.current
    var activeLeftIndex by remember(payload) { mutableStateOf<Int?>(null) }
    val canInteract = !isEvaluated && !isLocked
    val pairMap = currentAnswer?.leftToRightIndex.orEmpty()

    // Reverse lookup: original right index -> assigned left index (1-based badge)
    val rightToLeftMap = remember(pairMap) {
        pairMap.entries.associate { it.value to it.key }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.matching_instruction),
            style = MaterialTheme.typography.bodyMedium,
            color = InkSecondary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.matching_left_header),
                style = MaterialTheme.typography.labelMedium,
                color = InkSecondary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.matching_right_header),
                style = MaterialTheme.typography.labelMedium,
                color = InkSecondary,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Left column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                payload.pairs.forEachIndexed { leftIdx, pair ->
                    val assignedRight = pairMap[leftIdx]
                    val isSelectedForPairing = canInteract && activeLeftIndex == leftIdx
                    val isCorrectMatch = isEvaluated && assignedRight == leftIdx
                    val isWrongMatch = isEvaluated && assignedRight != leftIdx

                    val bg by animateColorAsState(
                        targetValue = when {
                            isEvaluated && isCorrectMatch -> CorrectGreenBg
                            isEvaluated && isWrongMatch -> WrongRedBg
                            isSelectedForPairing -> CobaltSoft
                            assignedRight != null -> CobaltSoft.copy(alpha = 0.45f)
                            else -> SurfaceWhite
                        },
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        label = "match_left_bg"
                    )
                    val border by animateColorAsState(
                        targetValue = when {
                            isEvaluated && isCorrectMatch -> CorrectGreenBorder
                            isEvaluated && isWrongMatch -> WrongRedBorder
                            isSelectedForPairing -> CobaltAccent
                            assignedRight != null -> CobaltBorder
                            else -> HairlineBorder
                        },
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        label = "match_left_border"
                    )

                    Surface(
                        onClick = {
                            if (!canInteract) return@Surface
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            if (assignedRight != null && activeLeftIndex == null) {
                                onPairChange(leftIdx, null)
                            } else {
                                activeLeftIndex = if (activeLeftIndex == leftIdx) null else leftIdx
                            }
                        },
                        enabled = canInteract,
                        shape = MaterialTheme.shapes.medium,
                        color = bg,
                        border = BorderStroke(if (isSelectedForPairing || isEvaluated) 1.5.dp else 1.dp, border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("match_left_$leftIdx")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            when {
                                                isEvaluated && isCorrectMatch -> CorrectGreen
                                                isEvaluated && isWrongMatch -> WrongRed
                                                assignedRight != null || isSelectedForPairing -> CobaltAccent
                                                else -> SurfaceMuted
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${leftIdx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (assignedRight != null || isSelectedForPairing || isEvaluated) {
                                            BackgroundPaper
                                        } else {
                                            InkPrimary
                                        }
                                    )
                                }
                                Text(
                                    text = pair.left,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = InkPrimary
                                )
                            }
                            if (isWrongMatch) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.matching_correct_pair, pair.right),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CorrectGreen
                                )
                            }
                        }
                    }
                }
            }

            // Right column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                shuffledRightIndices.forEach { originalRightIdx ->
                    val pairText = payload.pairs.getOrNull(originalRightIdx)?.right.orEmpty()
                    val linkedLeftIdx = rightToLeftMap[originalRightIdx]
                    val isCorrectlyLinked = isEvaluated && linkedLeftIdx == originalRightIdx
                    val isWronglyLinked = isEvaluated && linkedLeftIdx != originalRightIdx

                    val bg by animateColorAsState(
                        targetValue = when {
                            isEvaluated && isCorrectlyLinked -> CorrectGreenBg
                            isEvaluated && isWronglyLinked -> WrongRedBg
                            linkedLeftIdx != null -> CobaltSoft.copy(alpha = 0.5f)
                            else -> SurfaceWhite
                        },
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        label = "match_right_bg"
                    )
                    val border by animateColorAsState(
                        targetValue = when {
                            isEvaluated && isCorrectlyLinked -> CorrectGreenBorder
                            isEvaluated && isWronglyLinked -> WrongRedBorder
                            linkedLeftIdx != null -> CobaltBorder
                            activeLeftIndex != null -> CobaltAccent.copy(alpha = 0.5f)
                            else -> HairlineBorder
                        },
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        label = "match_right_border"
                    )

                    Surface(
                        onClick = {
                            if (!canInteract) return@Surface
                            val leftTarget = activeLeftIndex
                            if (leftTarget != null) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onPairChange(leftTarget, originalRightIdx)
                                activeLeftIndex = null
                            } else if (linkedLeftIdx != null) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onPairChange(linkedLeftIdx, null)
                            }
                        },
                        enabled = canInteract,
                        shape = MaterialTheme.shapes.medium,
                        color = bg,
                        border = BorderStroke(if (linkedLeftIdx != null || isEvaluated) 1.5.dp else 1.dp, border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("match_right_$originalRightIdx")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (linkedLeftIdx != null) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            when {
                                                isEvaluated && isCorrectlyLinked -> CorrectGreen
                                                isEvaluated && isWronglyLinked -> WrongRed
                                                else -> CobaltAccent
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${linkedLeftIdx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BackgroundPaper
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = InkSecondary.copy(alpha = 0.5f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = pairText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
