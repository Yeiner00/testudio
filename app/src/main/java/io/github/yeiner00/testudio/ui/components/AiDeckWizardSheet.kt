package io.github.yeiner00.testudio.ui.components

import android.content.ClipData
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.yeiner00.testudio.R
import io.github.yeiner00.testudio.data.model.QuestionType
import io.github.yeiner00.testudio.domain.DeckAuthoringGuide
import io.github.yeiner00.testudio.domain.DeckReview
import io.github.yeiner00.testudio.domain.DeckReviewer
import io.github.yeiner00.testudio.domain.JsonDeckImporter
import io.github.yeiner00.testudio.domain.looksLikeDeckJson
import io.github.yeiner00.testudio.ui.theme.BackgroundPaper
import io.github.yeiner00.testudio.ui.theme.CobaltAccent
import io.github.yeiner00.testudio.ui.theme.CorrectGreen
import io.github.yeiner00.testudio.ui.theme.CorrectGreenBorder
import io.github.yeiner00.testudio.ui.theme.HairlineBorder
import io.github.yeiner00.testudio.ui.theme.InkPrimary
import io.github.yeiner00.testudio.ui.theme.InkSecondary
import io.github.yeiner00.testudio.ui.theme.InputBorder
import io.github.yeiner00.testudio.ui.theme.JetBrainsMonoFamily
import io.github.yeiner00.testudio.ui.theme.SurfaceMuted
import io.github.yeiner00.testudio.ui.theme.SurfaceWhite
import io.github.yeiner00.testudio.ui.theme.WarningAmber
import io.github.yeiner00.testudio.ui.theme.WarningAmberBg
import io.github.yeiner00.testudio.ui.theme.WarningAmberBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val STEP_TOPIC = 1
private const val STEP_AI = 2
private const val STEP_REVIEW = 3

/** The answer is not saved, so a recreated wizard goes back to the step that asks for it. */
private val StepSaver = Saver<MutableState<Int>, Int>(
    save = { minOf(it.value, STEP_AI) },
    restore = { mutableStateOf(it) }
)

/** Result of reading the pasted AI answer: the deck summary, or why it is not a deck. */
private sealed interface PastedDeck {
    data object Reading : PastedDeck
    data class Valid(val review: DeckReview) : PastedDeck
    data class Invalid(val message: String) : PastedDeck
}

/**
 * Three steps to get a deck out of any AI chat: write the topic (the app fills in the
 * prompt), send it to the AI and come back with its answer copied (detected from the
 * clipboard), then review what the deck contains before importing it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiDeckWizardSheet(
    importError: String?,
    isImporting: Boolean,
    onDismiss: () -> Unit,
    onClearError: () -> Unit,
    onImport: (rawJson: String) -> Unit,
    /** Skips the AI steps: the user pastes a deck JSON they already have, then reviews it. */
    pasteOnly: Boolean = false
) {
    val context = LocalContext.current
    val shareChooserTitle = stringResource(R.string.wizard_share_chooser)
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberFullHeightSheetState()

    val firstStep = if (pasteOnly) STEP_AI else STEP_TOPIC
    var step by rememberSaveable(saver = StepSaver) { mutableStateOf(firstStep) }
    var topic by rememberSaveable { mutableStateOf("") }
    var questionCount by rememberSaveable { mutableStateOf(DeckAuthoringGuide.DEFAULT_QUESTION_COUNT) }
    var material by rememberSaveable { mutableStateOf("") }
    var showMaterial by rememberSaveable { mutableStateOf(false) }
    // Not saveable: a long AI answer could exceed the saved-state size limit.
    var answer by remember { mutableStateOf("") }
    var answerFromClipboard by remember { mutableStateOf(false) }
    // Last clipboard text already taken as an answer, so "Pegar otra respuesta" does not
    // bounce straight back to the same deck.
    var consumedClip by remember { mutableStateOf<String?>(null) }
    var promptCopied by remember { mutableStateOf(false) }
    var fixCopied by remember { mutableStateOf(false) }

    LaunchedEffect(promptCopied) {
        if (promptCopied) {
            delay(2000L)
            promptCopied = false
        }
    }
    LaunchedEffect(fixCopied) {
        if (fixCopied) {
            delay(2500L)
            fixCopied = false
        }
    }

    suspend fun readClipboardText(): String? =
        clipboard.getClipEntry()?.clipData?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)?.text?.toString()

    fun copyText(label: String, text: String) {
        coroutineScope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(label, text))) }
    }

    fun currentPrompt() = DeckAuthoringGuide.buildPrompt(topic, questionCount, material)

    val pasted by produceState<PastedDeck>(PastedDeck.Reading, answer) {
        value = PastedDeck.Reading
        value = withContext(Dispatchers.Default) {
            JsonDeckImporter.parseDeck(answer).fold(
                onSuccess = { PastedDeck.Valid(DeckReviewer.review(it)) },
                onFailure = { PastedDeck.Invalid(it.message ?: "") }
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceWhite,
        contentColor = InkPrimary
    ) {
        // ModalBottomSheet owns a separate Android window. The activity underneath
        // stays unfocused even after returning from the external AI app.
        if (step == STEP_AI && !pasteOnly && LocalWindowInfo.current.isWindowFocused) {
            LaunchedEffect(Unit) {
                // Let the system finish switching focus and any prompt copy complete.
                androidx.compose.runtime.withFrameNanos { }
                val text = runCatching { readClipboardText() }.getOrNull()
                if (text != null && text != consumedClip && looksLikeDeckJson(text)) {
                    consumedClip = text
                    answer = text
                    answerFromClipboard = true
                    onClearError()
                    step = STEP_REVIEW
                }
            }
        }

        // Back goes one step back and keeps what was written; on the first step it closes the sheet.
        BackHandler(enabled = step > firstStep) {
            onClearError()
            step -= 1
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            WizardHeader(step, pasteOnly)

            when (step) {
                STEP_TOPIC -> TopicStep(
                    topic = topic,
                    onTopicChange = {
                        if (it.length <= 500) topic = it
                        else android.widget.Toast.makeText(context, R.string.wizard_topic_limit, android.widget.Toast.LENGTH_LONG).show()
                    },
                    questionCount = questionCount,
                    onQuestionCountChange = { questionCount = it },
                    material = material,
                    onMaterialChange = {
                        // Bound saved state and the chooser's text payload on Android.
                        if (it.length <= 50000) material = it
                        else android.widget.Toast.makeText(context, R.string.wizard_notes_limit, android.widget.Toast.LENGTH_LONG).show()
                    },
                    showMaterial = showMaterial,
                    onShowMaterial = { showMaterial = true },
                    promptCopied = promptCopied,
                    onSend = {
                        val prompt = currentPrompt()
                        copyText("Testudio IA", prompt)
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, prompt)
                            // In its own task: opening Testudio from its icon clears whatever
                            // is above it in this one, which would close the AI chat.
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching {
                            context.startActivity(
                                Intent.createChooser(send, shareChooserTitle)
                            )
                        }
                        step = STEP_AI
                    },
                    onCopyOnly = {
                        copyText("Testudio IA", currentPrompt())
                        promptCopied = true
                        step = STEP_AI
                    }
                )

                STEP_AI -> AiStep(
                    answer = answer,
                    onAnswerChange = {
                        answer = it
                        answerFromClipboard = false
                    },
                    promptCopied = promptCopied,
                    onPaste = {
                        coroutineScope.launch {
                            val text = runCatching { readClipboardText() }.getOrNull()
                            if (!text.isNullOrBlank()) {
                                consumedClip = text
                                answer = text
                                answerFromClipboard = false
                            }
                        }
                    },
                    pasteOnly = pasteOnly,
                    onCopyPromptAgain = {
                        if (pasteOnly) {
                            copyText("Testudio JSON", JsonDeckImporter.SAMPLE_TEMPLATE_JSON)
                        } else {
                            copyText("Testudio IA", currentPrompt())
                        }
                        promptCopied = true
                    },
                    onReview = {
                        onClearError()
                        step = STEP_REVIEW
                    },
                    onBack = { step = STEP_TOPIC }
                )

                STEP_REVIEW -> ReviewStep(
                    pasted = pasted,
                    fromClipboard = answerFromClipboard,
                    importError = importError,
                    isImporting = isImporting,
                    fixCopied = fixCopied,
                    onCopyFix = { problems ->
                        copyText("Testudio corrección", DeckAuthoringGuide.buildFixPrompt(problems))
                        fixCopied = true
                    },
                    onImport = { onImport(answer) },
                    onPasteAgain = {
                        answer = ""
                        answerFromClipboard = false
                        onClearError()
                        step = STEP_AI
                    }
                )
            }
        }
    }
}

@Composable
private fun WizardHeader(step: Int, pasteOnly: Boolean) {
    val steps = if (pasteOnly) listOf(STEP_AI, STEP_REVIEW) else listOf(STEP_TOPIC, STEP_AI, STEP_REVIEW)
    val position = steps.indexOf(step) + 1
    val stepName = stringResource(
        when (step) {
            STEP_TOPIC -> R.string.wizard_step_topic
            STEP_AI -> if (pasteOnly) R.string.paste_step_paste else R.string.wizard_step_ai
            else -> R.string.wizard_step_review
        }
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(if (pasteOnly) R.string.paste_sheet_title else R.string.wizard_title),
            style = MaterialTheme.typography.headlineSmall,
            color = InkPrimary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            steps.forEach { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (index <= step) CobaltAccent else HairlineBorder)
                )
            }
        }
        Text(
            text = stringResource(R.string.wizard_step_counter, position, steps.size) + " · " + stepName,
            style = MaterialTheme.typography.labelLarge,
            color = InkSecondary,
            modifier = Modifier.testTag("wizard_step_label")
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopicStep(
    topic: String,
    onTopicChange: (String) -> Unit,
    questionCount: Int,
    onQuestionCountChange: (Int) -> Unit,
    material: String,
    onMaterialChange: (String) -> Unit,
    showMaterial: Boolean,
    onShowMaterial: () -> Unit,
    promptCopied: Boolean,
    onSend: () -> Unit,
    onCopyOnly: () -> Unit
) {
    val topicLabel = stringResource(R.string.wizard_topic_label)
    Text(text = topicLabel, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
    OutlinedTextField(
        value = topic,
        onValueChange = onTopicChange,
        placeholder = { Text(stringResource(R.string.wizard_topic_placeholder), color = InkSecondary) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors = fieldColors(),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = topicLabel }
            .testTag("wizard_topic_input")
    )

    Text(
        text = stringResource(R.string.wizard_count_label),
        style = MaterialTheme.typography.titleMedium,
        color = InkPrimary
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DeckAuthoringGuide.QUESTION_COUNT_OPTIONS.forEach { count ->
            FilterChip(
                selected = count == questionCount,
                onClick = { onQuestionCountChange(count) },
                label = { Text(count.toString()) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = InkPrimary,
                    selectedLabelColor = BackgroundPaper
                ),
                modifier = Modifier.testTag("wizard_count_$count")
            )
        }
    }

    if (showMaterial) {
        val materialLabel = stringResource(R.string.wizard_material_label)
        Text(text = materialLabel, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
        OutlinedTextField(
            value = material,
            onValueChange = onMaterialChange,
            placeholder = { Text(stringResource(R.string.wizard_material_placeholder), color = InkSecondary) },
            minLines = 4,
            maxLines = 8,
            shape = MaterialTheme.shapes.medium,
            colors = fieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = materialLabel }
                .testTag("wizard_material_input")
        )
    } else {
        TextButton(onClick = onShowMaterial, modifier = Modifier.testTag("wizard_material_toggle")) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = CobaltAccent, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.wizard_material_toggle), color = CobaltAccent)
        }
    }

    Text(
        text = stringResource(R.string.wizard_send_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = InkSecondary
    )
    PrimaryButton(
        text = stringResource(R.string.action_send_to_ai),
        icon = { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp)) },
        enabled = topic.isNotBlank(),
        onClick = onSend,
        testTag = "wizard_send_button"
    )
    CopyButton(
        text = stringResource(R.string.action_copy_only),
        copiedText = stringResource(R.string.wizard_prompt_copied),
        copied = promptCopied,
        enabled = topic.isNotBlank(),
        onClick = onCopyOnly,
        testTag = "wizard_copy_button"
    )
}

@Composable
private fun AiStep(
    answer: String,
    onAnswerChange: (String) -> Unit,
    promptCopied: Boolean,
    onPaste: () -> Unit,
    pasteOnly: Boolean,
    onCopyPromptAgain: () -> Unit,
    onReview: () -> Unit,
    onBack: () -> Unit
) {
    if (pasteOnly) {
        Text(
            text = stringResource(R.string.paste_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = InkSecondary
        )
    } else Surface(
        shape = MaterialTheme.shapes.medium,
        color = SurfaceMuted,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.wizard_ai_steps_title),
                style = MaterialTheme.typography.titleMedium,
                color = InkPrimary
            )
            Text(stringResource(R.string.wizard_ai_step_1), style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
            Text(stringResource(R.string.wizard_ai_step_2), style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
            Text(
                text = stringResource(R.string.wizard_waiting_clipboard),
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }

    val pasteLabel = stringResource(if (pasteOnly) R.string.paste_label else R.string.wizard_paste_label)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = pasteLabel,
            style = MaterialTheme.typography.labelLarge,
            color = InkPrimary,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onPaste, modifier = Modifier.testTag("wizard_paste_button")) {
            Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = CobaltAccent, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_paste_clipboard), color = CobaltAccent)
        }
    }
    OutlinedTextField(
        value = answer,
        onValueChange = onAnswerChange,
        textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, lineHeight = 18.sp, color = InkPrimary),
        minLines = 4,
        maxLines = 8,
        shape = MaterialTheme.shapes.medium,
        colors = fieldColors(),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = pasteLabel }
            .testTag("wizard_answer_input")
    )

    PrimaryButton(
        text = stringResource(R.string.action_review_deck),
        enabled = answer.isNotBlank(),
        onClick = onReview,
        testTag = "wizard_review_button"
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        if (pasteOnly) {
            Spacer(modifier = Modifier.width(1.dp))
        } else {
            TextButton(onClick = onBack) { Text(stringResource(R.string.action_back), color = InkSecondary) }
        }
        TextButton(onClick = onCopyPromptAgain, modifier = Modifier.testTag("wizard_copy_again_button")) {
            Text(
                text = stringResource(
                    when {
                        pasteOnly && promptCopied -> R.string.template_copied_inline
                        pasteOnly -> R.string.action_copy_template
                        promptCopied -> R.string.wizard_prompt_copied
                        else -> R.string.action_resend_prompt
                    }
                ),
                color = if (promptCopied) CorrectGreen else CobaltAccent
            )
        }
    }
}

@Composable
private fun ReviewStep(
    pasted: PastedDeck,
    fromClipboard: Boolean,
    importError: String?,
    isImporting: Boolean,
    fixCopied: Boolean,
    onCopyFix: (problems: List<String>) -> Unit,
    onImport: () -> Unit,
    onPasteAgain: () -> Unit
) {
    if (fromClipboard) {
        Text(
            text = stringResource(R.string.wizard_from_clipboard),
            style = MaterialTheme.typography.labelMedium,
            color = InkSecondary
        )
    }

    when (pasted) {
        PastedDeck.Reading -> Unit

        is PastedDeck.Invalid -> {
            Text(
                text = stringResource(R.string.wizard_review_error_title),
                style = MaterialTheme.typography.titleMedium,
                color = InkPrimary
            )
            ImportErrorCard(error = pasted.message)
            Text(
                text = stringResource(R.string.wizard_review_error_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary
            )
            CopyButton(
                text = stringResource(R.string.action_copy_fix_request),
                copiedText = stringResource(R.string.fix_request_copied),
                copied = fixCopied,
                onClick = { onCopyFix(listOf(pasted.message)) },
                testTag = "wizard_copy_fix_button"
            )
        }

        is PastedDeck.Valid -> {
            val review = pasted.review
            DeckSummaryCard(review)
            if (review.warnings.isEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CorrectGreen, modifier = Modifier.size(20.dp))
                    Text(
                        text = stringResource(R.string.wizard_review_ok),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CorrectGreen
                    )
                }
            } else {
                WarningsCard(review.warnings)
                CopyButton(
                    text = stringResource(R.string.action_copy_fix_request),
                    copiedText = stringResource(R.string.fix_request_copied),
                    copied = fixCopied,
                    onClick = { onCopyFix(review.warnings) },
                    testTag = "wizard_copy_fix_button"
                )
            }
            AnimatedVisibility(visible = importError != null) {
                ImportErrorCard(error = importError.orEmpty())
            }
            PrimaryButton(
                text = stringResource(R.string.action_import_deck),
                enabled = !isImporting,
                onClick = onImport,
                testTag = "wizard_import_button"
            )
        }
    }

    TextButton(onClick = onPasteAgain, modifier = Modifier.testTag("wizard_paste_again_button")) {
        Text(stringResource(R.string.action_paste_again), color = InkSecondary)
    }
}

@Composable
private fun DeckSummaryCard(review: DeckReview) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = SurfaceMuted,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wizard_summary_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = review.title, style = MaterialTheme.typography.titleLarge, color = InkPrimary)
            if (review.description.isNotBlank()) {
                Text(text = review.description, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
            }
            val unitsText = when {
                review.units.isEmpty() -> null
                review.unitsWithIntro > 0 ->
                    stringResource(R.string.wizard_review_units_intro, review.units.size, review.unitsWithIntro)
                else -> stringResource(R.string.wizard_review_units, review.units.size)
            }
            val countText = pluralStringResource(R.plurals.questions_count, review.questionCount, review.questionCount)
            Text(
                text = listOfNotNull(countText, unitsText).joinToString(" · "),
                style = MaterialTheme.typography.titleSmall,
                color = InkPrimary,
                modifier = Modifier.padding(top = 4.dp)
            )
            if (review.group.isNotBlank()) {
                Text(
                    text = stringResource(R.string.wizard_review_group, review.group),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
            val levelNames = listOf(R.string.level_name_1, R.string.level_name_2, R.string.level_name_3)
                .map { stringResource(it) }
            SummaryLine(
                label = stringResource(R.string.wizard_review_levels_title),
                value = review.levelCounts.entries
                    .filter { it.value > 0 }
                    .joinToString(" · ") { "${levelNames[it.key - 1]} ${it.value}" }
            )
            val typeNames = mapOf(
                QuestionType.SINGLE_CHOICE to stringResource(R.string.type_single),
                QuestionType.MULTIPLE_CHOICE to stringResource(R.string.type_multiple),
                QuestionType.TRUE_FALSE to stringResource(R.string.type_true_false),
                QuestionType.MATCHING to stringResource(R.string.type_matching)
            )
            SummaryLine(
                label = stringResource(R.string.wizard_review_types_title),
                value = QuestionType.entries
                    .mapNotNull { type -> review.typeCounts[type]?.let { "${typeNames.getValue(type)} $it" } }
                    .joinToString(" · ")
            )
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = InkSecondary, modifier = Modifier.width(64.dp))
        Text(text = value, style = MaterialTheme.typography.bodySmall, color = InkPrimary, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun WarningsCard(warnings: List<String>) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = WarningAmberBg,
        border = BorderStroke(1.dp, WarningAmberBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wizard_warnings_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(20.dp))
                Text(
                    text = pluralStringResource(R.plurals.wizard_review_warnings_title, warnings.size, warnings.size),
                    style = MaterialTheme.typography.titleSmall,
                    color = WarningAmber
                )
            }
            warnings.forEach { warning ->
                Text(text = "• $warning", style = MaterialTheme.typography.bodySmall, color = InkPrimary)
            }
            Text(
                text = stringResource(R.string.wizard_review_warnings_hint),
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
        }
    }
}

@Composable
private fun PrimaryButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    icon: (@Composable () -> Unit)? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = InkPrimary, contentColor = BackgroundPaper),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(testTag)
    ) {
        if (icon != null) {
            icon()
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun CopyButton(
    text: String,
    copiedText: String,
    copied: Boolean,
    onClick: () -> Unit,
    testTag: String,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, if (copied) CorrectGreenBorder else InputBorder),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
            contentDescription = null,
            tint = if (copied) CorrectGreen else InkPrimary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (copied) copiedText else text,
            style = MaterialTheme.typography.labelLarge,
            color = if (copied) CorrectGreen else InkPrimary
        )
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = InkPrimary,
    unfocusedBorderColor = InputBorder,
    focusedContainerColor = SurfaceMuted.copy(alpha = 0.5f),
    unfocusedContainerColor = SurfaceMuted.copy(alpha = 0.5f)
)
