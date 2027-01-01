package io.github.yeiner00.testudio.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selectableGroup
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.yeiner00.testudio.R
import io.github.yeiner00.testudio.data.model.QuestionPayload
import io.github.yeiner00.testudio.data.model.UserAnswer
import io.github.yeiner00.testudio.ui.theme.BackgroundPaper
import io.github.yeiner00.testudio.ui.theme.CobaltAccent
import io.github.yeiner00.testudio.ui.theme.CobaltBorder
import io.github.yeiner00.testudio.ui.theme.CobaltSoft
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
fun SingleChoiceInput(
    payload: QuestionPayload.SingleChoice,
    selectedIndex: Int?,
    isEvaluated: Boolean,
    isLocked: Boolean = isEvaluated,
    /** Order to show the options in, as original option indices. Answers stay in original indices. */
    displayOrder: List<Int> = payload.options.indices.toList(),
    onSelect: (Int) -> Unit
) {
    val view = LocalView.current
    Column(
        modifier = Modifier.semantics { selectableGroup() },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        displayOrder.forEachIndexed { position, index ->
            val option = payload.options[index]
            val isCorrectOption = index == payload.correctIndex
            val isChosen = index == selectedIndex
            // Read aloud by TalkBack once the answer is revealed: colour alone carries the verdict.
            val verdict = when {
                !isEvaluated -> null
                isCorrectOption && isChosen -> stringResource(R.string.a11y_option_chosen_correct)
                isCorrectOption -> stringResource(R.string.a11y_option_correct)
                isChosen -> stringResource(R.string.a11y_option_chosen_wrong)
                else -> null
            }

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
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                label = "single_bg"
            )
            val border by animateColorAsState(
                targetValue = targetBorder,
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                label = "single_border"
            )
            val contentAlpha = if (isEvaluated && !isCorrectOption && !isChosen) 0.55f else 1f

            val canInteract = !isEvaluated && !isLocked
            Surface(
                selected = isChosen,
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
                    .semantics {
                        role = Role.RadioButton
                        if (verdict != null) stateDescription = verdict
                    }
                    .testTag("single_option_$index")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val letter = ('A' + position).toString()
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
        modifier = Modifier
            .fillMaxWidth()
            .semantics { selectableGroup() },
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val choices = listOf(
            true to stringResource(R.string.label_true),
            false to stringResource(R.string.label_false)
        )
        choices.forEach { (value, label) ->
            val isCorrectChoice = value == payload.correctAnswer
            val isChosen = value == selectedAnswer
            val verdict = when {
                !isEvaluated -> null
                isCorrectChoice && isChosen -> stringResource(R.string.a11y_option_chosen_correct)
                isCorrectChoice -> stringResource(R.string.a11y_option_correct)
                isChosen -> stringResource(R.string.a11y_option_chosen_wrong)
                else -> null
            }

            val bg by animateColorAsState(
                targetValue = when {
                    !isEvaluated && isChosen -> CobaltSoft
                    !isEvaluated -> SurfaceWhite
                    isCorrectChoice -> CorrectGreenBg
                    isChosen -> WrongRedBg
                    else -> SurfaceWhite
                },
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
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
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                label = "tf_border"
            )

            val canInteract = !isEvaluated && !isLocked
            Surface(
                selected = isChosen,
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
                    // Minimum, not fixed: the label grows with the system font size.
                    .heightIn(min = 104.dp)
                    .alpha(if (isEvaluated && !isCorrectChoice && !isChosen) 0.5f else 1f)
                    .semantics {
                        role = Role.RadioButton
                        if (verdict != null) stateDescription = verdict
                    }
                    .testTag(if (value) "tf_true_button" else "tf_false_button")
            ) {
                Column(
                    modifier = Modifier
                        .heightIn(min = 104.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = if (value) Icons.Rounded.Check else Icons.Rounded.Close,
                        // The text label below already names the choice.
                        contentDescription = null,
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
    /** Order to show the options in, as original option indices. Answers stay in original indices. */
    displayOrder: List<Int> = payload.options.indices.toList(),
    onToggle: (Int) -> Unit
) {
    val view = LocalView.current
    val correctSet = remember(payload) { payload.correctIndices.toSet() }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        displayOrder.forEach { index ->
            val option = payload.options[index]
            val isSelected = index in selectedIndices
            val isCorrect = index in correctSet
            val isMissedCorrect = isEvaluated && isCorrect && !isSelected
            val isWrongSelected = isEvaluated && isSelected && !isCorrect
            val isRightSelected = isEvaluated && isSelected && isCorrect
            val verdict = when {
                isRightSelected -> stringResource(R.string.a11y_option_chosen_correct)
                isWrongSelected -> stringResource(R.string.a11y_option_chosen_wrong)
                isMissedCorrect -> stringResource(R.string.a11y_option_missed)
                else -> null
            }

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
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                label = "mc_bg"
            )
            val border by animateColorAsState(
                targetValue = targetBorder,
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                label = "mc_border"
            )

            val canInteract = !isEvaluated && !isLocked
            Surface(
                checked = isSelected,
                onCheckedChange = {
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
                    .semantics {
                        role = Role.Checkbox
                        if (verdict != null) stateDescription = verdict
                    }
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
                    val assignedText = assignedRight?.let { payload.pairs.getOrNull(it)?.right }
                    val leftState = when {
                        isSelectedForPairing -> stringResource(R.string.a11y_matching_selected)
                        assignedText == null -> stringResource(R.string.a11y_matching_unpaired)
                        isCorrectMatch -> stringResource(R.string.a11y_matching_paired_correct, assignedText)
                        isWrongMatch -> stringResource(R.string.a11y_matching_paired_wrong, assignedText)
                        else -> stringResource(R.string.a11y_matching_paired, assignedText)
                    }

                    val bg by animateColorAsState(
                        targetValue = when {
                            isEvaluated && isCorrectMatch -> CorrectGreenBg
                            isEvaluated && isWrongMatch -> WrongRedBg
                            isSelectedForPairing -> CobaltSoft
                            assignedRight != null -> CobaltSoft.copy(alpha = 0.45f)
                            else -> SurfaceWhite
                        },
                        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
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
                        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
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
                            .semantics {
                                selected = isSelectedForPairing
                                stateDescription = leftState
                            }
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
                    val linkedLeftText = linkedLeftIdx?.let { idx ->
                        payload.pairs.getOrNull(idx)?.left?.let { "${idx + 1}. $it" }
                    }
                    val rightState = when {
                        linkedLeftText == null -> stringResource(R.string.a11y_matching_unpaired)
                        isCorrectlyLinked -> stringResource(R.string.a11y_matching_paired_correct, linkedLeftText)
                        isWronglyLinked -> stringResource(R.string.a11y_matching_paired_wrong, linkedLeftText)
                        else -> stringResource(R.string.a11y_matching_paired, linkedLeftText)
                    }

                    val bg by animateColorAsState(
                        targetValue = when {
                            isEvaluated && isCorrectlyLinked -> CorrectGreenBg
                            isEvaluated && isWronglyLinked -> WrongRedBg
                            linkedLeftIdx != null -> CobaltSoft.copy(alpha = 0.5f)
                            else -> SurfaceWhite
                        },
                        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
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
                        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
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
                            .semantics { stateDescription = rightState }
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
