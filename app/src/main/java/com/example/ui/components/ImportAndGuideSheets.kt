package com.example.ui.components

import android.content.ClipData
import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.DeckAuthoringGuide
import com.example.domain.JsonDeckImporter
import com.example.ui.screens.JsonFileContent
import com.example.ui.screens.JsonFileError
import com.example.ui.theme.BackgroundPaper
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CobaltBorder
import com.example.ui.theme.CobaltSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.LaunchedEffect
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenBorder
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineBorderStrong
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InputBorder
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.WrongRed
import com.example.ui.theme.WrongRedBg
import com.example.ui.theme.WrongRedBorder
import kotlinx.coroutines.delay

/** File name shown by the system picker, used to tell the user which file failed. */
private fun displayNameOf(resolver: ContentResolver, uri: Uri): String? =
    runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportDeckModalSheet(
    importError: String?,
    isImporting: Boolean,
    onDismiss: () -> Unit,
    onClearError: () -> Unit,
    onImportRawJson: (String) -> Unit,
    onImportFiles: (files: List<JsonFileContent>, readErrors: List<JsonFileError>) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenAiWizard: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberFullHeightSheetState()
    var pastedJson by remember { mutableStateOf("") }

    val openDocumentsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            onClearError()
            coroutineScope.launch {
                val contents = mutableListOf<JsonFileContent>()
                val readErrors = mutableListOf<JsonFileError>()
                withContext(Dispatchers.IO) {
                    uris.forEachIndexed { index, uri ->
                        val name = displayNameOf(context.contentResolver, uri) ?: "Archivo ${index + 1}"
                        runCatching {
                            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                                ?: error("No se pudo abrir el archivo.")
                        }.fold(
                            onSuccess = { contents += JsonFileContent(name, it) },
                            onFailure = { err ->
                                readErrors += JsonFileError(name, err.message ?: "Error al leer el archivo.")
                            }
                        )
                    }
                }
                onImportFiles(contents, readErrors)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceWhite,
        contentColor = InkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.import_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
                color = InkPrimary
            )

            Surface(
                onClick = onOpenAiWizard,
                enabled = !isImporting,
                shape = MaterialTheme.shapes.medium,
                color = CobaltSoft,
                border = BorderStroke(1.dp, CobaltBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("open_ai_wizard_button")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = CobaltAccent,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.import_ai_entry_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        Text(
                            text = stringResource(R.string.import_ai_entry_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.import_or_existing),
                style = MaterialTheme.typography.labelLarge,
                color = InkSecondary,
                modifier = Modifier.padding(top = 4.dp)
            )

            Surface(
                onClick = {
                    openDocumentsLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                enabled = !isImporting,
                shape = MaterialTheme.shapes.medium,
                color = SurfaceMuted,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("pick_json_file_button")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.UploadFile,
                        contentDescription = stringResource(R.string.import_from_file),
                        tint = CobaltAccent,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.import_from_file),
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        Text(
                            text = stringResource(R.string.import_from_file_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                    }
                }
            }

            HorizontalDivider(color = HairlineBorder)

            val pasteLabel = stringResource(R.string.import_paste_label)
            Text(
                text = pasteLabel,
                style = MaterialTheme.typography.labelLarge,
                color = InkPrimary
            )

            OutlinedTextField(
                value = pastedJson,
                onValueChange = {
                    pastedJson = it
                    onClearError()
                },
                placeholder = {
                    Text(
                        text = stringResource(R.string.import_paste_hint),
                        style = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 12.sp),
                        color = InkSecondary
                    )
                },
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = InkPrimary
                ),
                minLines = 5,
                maxLines = 9,
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = InkPrimary,
                    unfocusedBorderColor = InputBorder,
                    focusedContainerColor = SurfaceMuted.copy(alpha = 0.5f),
                    unfocusedContainerColor = SurfaceMuted.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    // Ties the visible label above to the field for TalkBack.
                    .semantics { contentDescription = pasteLabel }
                    .testTag("paste_json_input")
            )

            val visibleError = importError
            AnimatedVisibility(visible = visibleError != null) {
                ImportErrorCard(error = visibleError.orEmpty())
            }

            Button(
                onClick = { onImportRawJson(pastedJson) },
                enabled = pastedJson.isNotBlank() && !isImporting,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = InkPrimary,
                    contentColor = BackgroundPaper
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("submit_pasted_json_button")
            ) {
                Text(
                    text = stringResource(R.string.action_import_text),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            OutlinedButton(
                onClick = onOpenGuide,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, HairlineBorderStrong),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("json_guide_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    tint = InkSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_view_json_example),
                    style = MaterialTheme.typography.labelLarge,
                    color = InkPrimary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JsonGuideModalSheet(
    onDismiss: () -> Unit,
    onTemplateCopied: () -> Unit
) {
    val sheetState = rememberFullHeightSheetState()
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    var copiedFeedback by remember { mutableStateOf(false) }
    var aiPromptCopied by remember { mutableStateOf(false) }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            delay(2000L)
            copiedFeedback = false
        }
    }
    LaunchedEffect(aiPromptCopied) {
        if (aiPromptCopied) {
            delay(2000L)
            aiPromptCopied = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceWhite,
        contentColor = InkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.guide_title),
                style = MaterialTheme.typography.headlineSmall,
                color = InkPrimary
            )

            Text(
                text = stringResource(R.string.guide_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary
            )

            Text(
                text = stringResource(R.string.guide_ai_title),
                style = MaterialTheme.typography.titleMedium,
                color = InkPrimary
            )
            Text(
                text = stringResource(R.string.guide_ai_body),
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary
            )
            OutlinedButton(
                onClick = {
                    coroutineScope.launch {
                        clipboard.setClipEntry(
                            ClipEntry(ClipData.newPlainText("Testudio IA", DeckAuthoringGuide.AI_PROMPT))
                        )
                    }
                    aiPromptCopied = true
                },
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (aiPromptCopied) CorrectGreenBorder else InkPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("copy_ai_prompt_button")
            ) {
                Icon(
                    imageVector = if (aiPromptCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    tint = if (aiPromptCopied) CorrectGreen else InkPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (aiPromptCopied) R.string.ai_prompt_copied_inline else R.string.action_copy_ai_prompt
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (aiPromptCopied) CorrectGreen else InkPrimary
                )
            }

            HorizontalDivider(color = HairlineBorder)

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = SurfaceMuted,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(14.dp)
                ) {
                    Text(
                        text = JsonDeckImporter.SAMPLE_TEMPLATE_JSON,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = InkPrimary
                        )
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    coroutineScope.launch {
                        clipboard.setClipEntry(
                            ClipEntry(ClipData.newPlainText("Testudio JSON", JsonDeckImporter.SAMPLE_TEMPLATE_JSON))
                        )
                    }
                    copiedFeedback = true
                    onTemplateCopied()
                },
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (copiedFeedback) CorrectGreenBorder else InkPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("copy_template_button")
            ) {
                Icon(
                    imageVector = if (copiedFeedback) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    tint = if (copiedFeedback) CorrectGreen else InkPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (copiedFeedback) R.string.template_copied_inline else R.string.action_copy_template
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (copiedFeedback) CorrectGreen else InkPrimary
                )
            }
        }
    }
}

/**
 * Import error with a copy button, so the exact message can be pasted to an AI (or anyone)
 * to fix the deck file. The text is also selectable.
 */
@Composable
internal fun ImportErrorCard(error: String) {
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(2000L)
            copied = false
        }
    }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = WrongRedBg,
        border = BorderStroke(1.dp, WrongRedBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("import_error_card")
    ) {
        Column(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 4.dp)
        ) {
            Row(
                modifier = Modifier.padding(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = WrongRed,
                    modifier = Modifier.size(20.dp)
                )
                SelectionContainer(modifier = Modifier.weight(1f)) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WrongRed
                    )
                }
            }
            TextButton(
                onClick = {
                    val report = "Error al importar un mazo JSON en Testudio:\n\n$error"
                    coroutineScope.launch {
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Error de importación", report)))
                    }
                    copied = true
                },
                modifier = Modifier
                    .align(Alignment.End)
                    .testTag("copy_import_error_button")
            ) {
                Icon(
                    imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    tint = if (copied) CorrectGreen else InkPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(if (copied) R.string.import_error_copied else R.string.action_copy_error),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (copied) CorrectGreen else InkPrimary
                )
            }
        }
    }
}

/** Sheet that opens fully expanded and skips the half-open state. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberFullHeightSheetState(): SheetState = rememberBottomSheetState(
    initialValue = SheetValue.Hidden,
    enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
)
