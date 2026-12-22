package com.zelton.feature.tool

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.zelton.core.io.SafFileHelper
import com.zelton.core.smart.SmartPayloadParser
import com.zelton.designsystem.components.BeeMascot
import com.zelton.designsystem.components.BeeState
import com.zelton.designsystem.components.LocalStatusBadge
import com.zelton.designsystem.components.OfflineModeBanner
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonCategoryChip
import com.zelton.designsystem.components.ZeltonCategoryIcon
import com.zelton.designsystem.components.ZeltonErrorBanner
import com.zelton.designsystem.components.ZeltonFileItem
import com.zelton.designsystem.components.ZeltonFilePicker
import com.zelton.designsystem.components.ZeltonLoadingIndicator
import com.zelton.designsystem.components.ZeltonLoadingState
import com.zelton.designsystem.components.ZeltonOutlinedButton
import com.zelton.designsystem.components.ZeltonPrimaryButton
import com.zelton.designsystem.components.ZeltonSlider
import com.zelton.designsystem.components.ZeltonSnackbarHost
import com.zelton.designsystem.components.ZeltonTextButton
import com.zelton.designsystem.components.ZeltonToolCompactRow
import com.zelton.designsystem.components.ZeltonTopBar
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.designsystem.typography.ZeltonMonoStyle
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ToolInputType
import com.zelton.domain.model.ToolOption
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolScreen(
    onBack: () -> Unit,
    onOpenTool: (String) -> Unit = {},
    viewModel: ToolViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val def = state.definition
    val colors = ZeltonTheme.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    var snackbarIsError by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val inputFocusRequester = remember { FocusRequester() }
    val motionDuration = rememberMotionDuration(240)

    if (def == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.backgroundPrimary),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Tool not found",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textSecondary
            )
        }
        return
    }

    var converterTargetKey by rememberSaveable(def.id) {
        mutableStateOf(
            if (def.id == "util_temperature") "Fahrenheit (°F)"
            else "Secondary (km/lb/mph/GB)"
        )
    }
    var inspectedFile by remember { mutableStateOf<GeneratedFile?>(null) }
    var showInfoSheet by rememberSaveable(def.id) { mutableStateOf(false) }
    var showBatchFolderDialog by rememberSaveable(def.id) { mutableStateOf(false) }
    var pendingFolderFiles by remember(def.id) { mutableStateOf<List<GeneratedFile>>(emptyList()) }
    var folderNameInput by rememberSaveable(def.id) { mutableStateOf("zelton_extracted") }

    var textFieldValue by remember(def.id) { mutableStateOf(TextFieldValue(state.textInput)) }
    LaunchedEffect(state.textInput) {
        if (state.textInput != textFieldValue.text) {
            textFieldValue = TextFieldValue(
                text = state.textInput,
                selection = TextRange(state.textInput.length)
            )
        }
    }

    val showMessage: (String, Boolean) -> Unit = { msg, isErr ->
        snackbarIsError = isErr
        coroutineScope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            val isErr = msg.contains("fail", ignoreCase = true) ||
                msg.contains("error", ignoreCase = true) ||
                msg.contains("unable", ignoreCase = true)
            snackbarIsError = isErr
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val textFileImporter = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.loadTextFromUri(uri.toString())
        }
    }

    val singleFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.addInputUris(listOf(uri.toString()), replaceExisting = true)
        }
    }

    val multiFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            viewModel.addInputUris(uris.map { it.toString() }, replaceExisting = false)
        }
    }

    val createExportDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { targetUri ->
        viewModel.completePendingExport(targetUri?.toString())
    }

    val openBatchFolderTree = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        viewModel.completePendingBatchFolderExport(treeUri?.toString())
    }

    val launchShareIntent: (Intent, String) -> Unit = { intent, title ->
        runCatching {
            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        }.onFailure {
            showMessage("No app available to share this output", true)
        }
    }

    val handleReset = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        viewModel.reset()
        inspectedFile = null
        showBatchFolderDialog = false
        pendingFolderFiles = emptyList()
        textFieldValue = TextFieldValue("")
        converterTargetKey = if (def.id == "util_temperature") {
            "Fahrenheit (°F)"
        } else {
            "Secondary (km/lb/mph/GB)"
        }
    }

    val handlePasteText = {
        val clip = clipboard.getText()?.text
        if (!clip.isNullOrEmpty()) {
            viewModel.onTextInputChanged(clip)
        } else {
            showMessage("Clipboard is empty", false)
        }
    }

    val handleJumpToError: (Int, Int?) -> Unit = { line, col ->
        val offset = computeOffset(textFieldValue.text, line, col ?: 1)
        textFieldValue = textFieldValue.copy(selection = TextRange(offset))
        coroutineScope.launch {
            listState.animateScrollToItem(1)
            runCatching { inputFocusRequester.requestFocus() }
        }
    }

    val handleSaveFile: (GeneratedFile) -> Unit = { file ->
        viewModel.prepareFileExport(file)
        createExportDoc.launch(file.displayName)
    }

    val handleShareFile: (GeneratedFile) -> Unit = { file ->
        val intent = viewModel.buildShareFileIntent(file)
        if (intent != null) {
            launchShareIntent(intent, "Share ${file.displayName}")
        } else {
            showMessage("File is no longer available to share", true)
        }
    }

    val handleDownloadAllAsZip: (List<GeneratedFile>) -> Unit = { files ->
        if (files.isNotEmpty()) {
            viewModel.prepareZipDownload(files, "zelton_${def.id}_bundle.zip") { zipFile ->
                createExportDoc.launch(zipFile.displayName)
            }
        }
    }

    val handleSaveAllToNewFolder: (List<GeneratedFile>) -> Unit = { files ->
        if (files.isNotEmpty()) {
            val optionFolderName = state.options["folderName"]?.trim().orEmpty()
            val firstInputBase = state.selectedFiles.firstOrNull()?.displayName
                ?.substringBeforeLast('.')
                ?.replace(Regex("[^A-Za-z0-9._-]"), "_")
                ?.takeIf { it.isNotBlank() }
            folderNameInput = when {
                optionFolderName.isNotBlank() && optionFolderName != "zelton_extracted" -> optionFolderName
                firstInputBase != null && def.id == "files_zip" -> "${firstInputBase}_extracted"
                else -> optionFolderName.ifBlank { "zelton_${def.id}" }
            }
            pendingFolderFiles = files
            showBatchFolderDialog = true
        }
    }

    val handleCopyText: (String) -> Unit = { text ->
        clipboard.setText(AnnotatedString(text))
        showMessage("Copied output to clipboard", false)
    }

    val handleExportText: (ToolExecutionResult.TextOutput) -> Unit = { output ->
        viewModel.prepareTextExport(output)
        createExportDoc.launch("zelton_${def.id}.${output.extension}")
    }

    val handleShareText: (ToolExecutionResult.TextOutput) -> Unit = { output ->
        viewModel.shareTextOutput(output, def.id) { intent ->
            launchShareIntent(intent, "Share Output")
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = {
            ZeltonSnackbarHost(
                hostState = snackbarHostState,
                isError = snackbarIsError
            )
        },
        topBar = {
            ZeltonTopBar(
                title = def.name,
                subtitle = def.category.displayName,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showInfoSheet = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Tool Info",
                            tint = colors.textSecondary
                        )
                    }
                    IconButton(onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.toggleFavorite()
                    }) {
                        Icon(
                            imageVector = if (state.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = if (state.isFavorite) "Remove favorite" else "Favorite",
                            tint = if (state.isFavorite) colors.primaryAccent else colors.textSecondary
                        )
                    }
                    IconButton(onClick = handleReset) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reset",
                            tint = colors.textSecondary
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .navigationBarsPadding()
                .animateContentSize(animationSpec = tween(durationMillis = motionDuration)),
            contentPadding = PaddingValues(ZeltonSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Item 0: Tool Header
            item(key = "tool_header") {
                ToolHeaderSection(
                    def = def,
                    offlineOnlyMode = state.offlineOnlyMode
                )
            }

            // Route to specialized vs standard layouts
            when {
                def.specialUiKey != null -> {
                    item(key = "special_panel_${def.specialUiKey}") {
                        Box(
                            modifier = Modifier
                                .widthIn(max = ZeltonSpacing.toolWidthMax)
                                .fillMaxWidth()
                        ) {
                            val onRemoveByUri: (String) -> Unit = { uri ->
                                val idx = state.selectedFiles.indexOfFirst { it.uriString == uri }
                                if (idx >= 0) viewModel.removeInputFile(idx)
                            }
                            val onSaveFolderWithName: (List<GeneratedFile>, String) -> Unit = { files, folderName ->
                                if (files.isNotEmpty()) {
                                    folderNameInput = folderName.ifBlank { "zelton_${def.id}" }
                                    pendingFolderFiles = files
                                    showBatchFolderDialog = true
                                }
                            }
                            val onDownloadZipWithName: (List<GeneratedFile>, String) -> Unit = { files, zipName ->
                                if (files.isNotEmpty()) {
                                    viewModel.prepareZipDownload(
                                        files,
                                        zipName.ifBlank { "zelton_${def.id}_bundle.zip" }
                                    ) { zipFile ->
                                        createExportDoc.launch(zipFile.displayName)
                                    }
                                }
                            }
                            when (def.specialUiKey) {
                                "stopwatch_timer" -> StopwatchTimerPanel()
                                "calculator" -> CalculatorPanel(
                                    onShowMessage = { msg -> showMessage(msg, false) }
                                )
                                "qr_scanner" -> QrScannerProStudioPanel(
                                    def = def,
                                    state = state,
                                    onPickImage = { singleFilePicker.launch(arrayOf("image/*")) },
                                    onRunNow = viewModel::runNow,
                                    onOpenTool = onOpenTool,
                                    onShowMessage = showMessage
                                )
                                "qr_generator_studio" -> QrGeneratorProStudioPanel(
                                    def = def,
                                    state = state,
                                    textFieldValue = textFieldValue,
                                    onTextFieldValueChange = { next ->
                                        textFieldValue = next
                                        viewModel.onTextInputChanged(next.text)
                                    },
                                    onOptionChanged = viewModel::onOptionChanged,
                                    onRunNow = viewModel::runNow,
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it }
                                )
                                "qr_batch_reader_studio" -> QrBatchReaderStudioPanel(
                                    def = def,
                                    state = state,
                                    onPickImages = { multiFilePicker.launch(arrayOf("image/*")) },
                                    onRemoveFile = viewModel::removeInputFile,
                                    onMoveFile = viewModel::moveInputFile,
                                    onRunNow = viewModel::runNow,
                                    onOpenTool = onOpenTool,
                                    onShowMessage = showMessage
                                )
                                "gps_geotag_studio" -> GpsGeotagStudioPanel(
                                    initialToolId = def.id,
                                    offlineOnlyMode = state.offlineOnlyMode,
                                    initialSelectedUri = state.selectedFiles.firstOrNull()?.uriString,
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it },
                                    onShowMessage = showMessage
                                )
                                "signature_pad" -> SignaturePadPanel(
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it }
                                )
                                "audio_recorder" -> AudioRecorderPanel(
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it }
                                )
                                "html_preview" -> HtmlPreviewPanel(
                                    initialSample = def.sampleInput.orEmpty()
                                )
                                "js_playground" -> JsPlaygroundPanel(
                                    initialSample = def.sampleInput.orEmpty()
                                )
                                "sql_playground" -> SqlPlaygroundPanel(
                                    initialSample = def.sampleInput.orEmpty()
                                )
                                "pomodoro_timer" -> PomodoroPanel()
                                "flashcard_quiz" -> FlashcardQuizPanel()
                                "video_to_gif_studio" -> VideoToGifStudioPanel(
                                    def = def,
                                    state = state,
                                    onPickVideo = { singleFilePicker.launch(arrayOf("video/*")) },
                                    onOptionChanged = viewModel::onOptionChanged,
                                    onRunNow = viewModel::runNow,
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it },
                                    onShowMessage = showMessage
                                )
                                "image_to_gif_studio" -> ImageToGifStudioPanel(
                                    def = def,
                                    state = state,
                                    onPickImages = { multiFilePicker.launch(arrayOf("image/*")) },
                                    onRemoveFile = viewModel::removeInputFile,
                                    onMoveFile = viewModel::moveInputFile,
                                    onOptionChanged = viewModel::onOptionChanged,
                                    onRunNow = viewModel::runNow,
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it }
                                )
                                "image_meme_studio" -> ImageMemeCaptionStudioPanel(
                                    def = def,
                                    state = state,
                                    onPickImage = { singleFilePicker.launch(arrayOf("image/*")) },
                                    onRemoveFile = viewModel::removeInputFile,
                                    onOptionChanged = viewModel::onOptionChanged,
                                    onRunNow = viewModel::runNow,
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it }
                                )
                                "image_crop_studio" -> ImageCropStudioPanel(
                                    def = def,
                                    state = state,
                                    onPickImage = { singleFilePicker.launch(arrayOf("image/*")) },
                                    onRemoveFile = viewModel::removeInputFile,
                                    onOptionChanged = viewModel::onOptionChanged,
                                    onRunNow = viewModel::runNow,
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it }
                                )
                                "image_filters_studio" -> ImageFiltersStudioPanel(
                                    def = def,
                                    state = state,
                                    onPickImage = { singleFilePicker.launch(arrayOf("image/*")) },
                                    onRemoveFile = viewModel::removeInputFile,
                                    onOptionChanged = viewModel::onOptionChanged,
                                    onRunNow = viewModel::runNow,
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it }
                                )
                                "image_watermark_studio" -> ImageWatermarkStudioPanel(
                                    def = def,
                                    state = state,
                                    onPickImages = { multiFilePicker.launch(arrayOf("image/*")) },
                                    onRemoveFile = viewModel::removeInputFile,
                                    onOptionChanged = viewModel::onOptionChanged,
                                    onRunNow = viewModel::runNow,
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it }
                                )
                                "pdf_workbench" -> PdfWorkbenchPanel(
                                    def = def,
                                    state = state,
                                    onPickPdf = { singleFilePicker.launch(arrayOf("application/pdf")) },
                                    onRemoveFile = viewModel::removeInputFile,
                                    onOptionChanged = viewModel::onOptionChanged,
                                    onRunNow = viewModel::runNow,
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it }
                                )
                                "media_trim_studio" -> MediaTrimStudioPanel(
                                    def = def,
                                    state = state,
                                    onPickMedia = {
                                        val mimes = if (def.inputType == ToolInputType.AUDIO) {
                                            arrayOf("audio/*", "application/ogg")
                                        } else {
                                            arrayOf("video/*")
                                        }
                                        singleFilePicker.launch(mimes)
                                    },
                                    onRemoveFile = viewModel::removeInputFile,
                                    onOptionChanged = viewModel::onOptionChanged,
                                    onRunNow = viewModel::runNow,
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it }
                                )
                                "dev_pro_studio" -> DevProStudioPanel(
                                    def = def,
                                    state = state,
                                    textFieldValue = textFieldValue,
                                    onTextFieldValueChange = { next ->
                                        textFieldValue = next
                                        viewModel.onTextInputChanged(next.text)
                                    },
                                    onPasteClick = handlePasteText,
                                    onLoadSampleClick = viewModel::loadSample,
                                    onOptionChanged = viewModel::onOptionChanged,
                                    onRunNow = viewModel::runNow,
                                    onCopyOutput = handleCopyText,
                                    onExportOutput = handleExportText,
                                    onShareOutput = handleShareText
                                )
                                "dev_network_crypto_studio" -> DevNetworkCryptoStudioPanel(
                                    def = def,
                                    state = state,
                                    textFieldValue = textFieldValue,
                                    onTextFieldValueChange = { next ->
                                        textFieldValue = next
                                        viewModel.onTextInputChanged(next.text)
                                    },
                                    onPasteClick = handlePasteText,
                                    onLoadSampleClick = viewModel::loadSample,
                                    onOptionChanged = viewModel::onOptionChanged,
                                    onRunNow = viewModel::runNow,
                                    onCopyOutput = handleCopyText,
                                    onExportOutput = handleExportText,
                                    onShareOutput = handleShareText,
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it }
                                )
                                "image_studio_pro" -> ImageStudioProPanel(
                                    def = def,
                                    state = state,
                                    textFieldValue = textFieldValue,
                                    onTextFieldValueChange = { next ->
                                        textFieldValue = next
                                        viewModel.onTextInputChanged(next.text)
                                    },
                                    onPickSingleFile = { mimes -> singleFilePicker.launch(mimes) },
                                    onPickMultiFiles = { mimes -> multiFilePicker.launch(mimes) },
                                    onRemoveFile = onRemoveByUri,
                                    onMoveFile = viewModel::moveInputFile,
                                    onOptionChanged = viewModel::onOptionChanged,
                                    onRunNow = viewModel::runNow,
                                    onCopyText = handleCopyText,
                                    onExportText = handleExportText,
                                    onShareText = handleShareText,
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it },
                                    onSaveAllToNewFolder = onSaveFolderWithName,
                                    onDownloadAllAsZip = onDownloadZipWithName
                                )
                                "pdf_doc_pro" -> PdfDocStudioProPanel(
                                    def = def,
                                    state = state,
                                    textFieldValue = textFieldValue,
                                    onTextFieldValueChange = { next ->
                                        textFieldValue = next
                                        viewModel.onTextInputChanged(next.text)
                                    },
                                    onPickSingleFile = { mimes -> singleFilePicker.launch(mimes) },
                                    onPickMultiFiles = { mimes -> multiFilePicker.launch(mimes) },
                                    onRemoveFile = onRemoveByUri,
                                    onMoveFile = viewModel::moveInputFile,
                                    onOptionChanged = viewModel::onOptionChanged,
                                    onRunNow = viewModel::runNow,
                                    onCopyText = handleCopyText,
                                    onExportText = handleExportText,
                                    onShareText = handleShareText,
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it },
                                    onSaveAllToNewFolder = onSaveFolderWithName,
                                    onDownloadAllAsZip = onDownloadZipWithName
                                )
                                "media_studio_pro" -> MediaAudioVideoStudioPanel(
                                    def = def,
                                    state = state,
                                    textFieldValue = textFieldValue,
                                    onTextFieldValueChange = { next ->
                                        textFieldValue = next
                                        viewModel.onTextInputChanged(next.text)
                                    },
                                    onPickSingleFile = { mimes -> singleFilePicker.launch(mimes) },
                                    onPickMultiFiles = { mimes -> multiFilePicker.launch(mimes) },
                                    onRemoveFile = onRemoveByUri,
                                    onMoveFile = viewModel::moveInputFile,
                                    onOptionChanged = viewModel::onOptionChanged,
                                    onRunNow = viewModel::runNow,
                                    onCopyText = handleCopyText,
                                    onExportText = handleExportText,
                                    onShareText = handleShareText,
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it },
                                    onSaveAllToNewFolder = onSaveFolderWithName,
                                    onDownloadAllAsZip = onDownloadZipWithName
                                )
                                "data_studio_pro" -> DataStudioProPanel(
                                    def = def,
                                    state = state,
                                    textFieldValue = textFieldValue,
                                    onTextFieldValueChange = { next ->
                                        textFieldValue = next
                                        viewModel.onTextInputChanged(next.text)
                                    },
                                    onPasteClick = handlePasteText,
                                    onOpenTextFileClick = {
                                        textFileImporter.launch(arrayOf("text/*", "application/json", "*/*"))
                                    },
                                    onLoadSampleClick = viewModel::loadSample,
                                    onPickSingleFile = { mimes -> singleFilePicker.launch(mimes) },
                                    onPickMultiFiles = { mimes -> multiFilePicker.launch(mimes) },
                                    onRemoveFile = onRemoveByUri,
                                    onOptionChanged = viewModel::onOptionChanged,
                                    onRunNow = viewModel::runNow,
                                    onCopyText = handleCopyText,
                                    onExportText = handleExportText,
                                    onShareText = handleShareText,
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it }
                                )
                                "text_studio_pro" -> TextStudioProPanel(
                                    def = def,
                                    state = state,
                                    textFieldValue = textFieldValue,
                                    onTextFieldValueChange = { next ->
                                        textFieldValue = next
                                        viewModel.onTextInputChanged(next.text)
                                    },
                                    onPasteClick = handlePasteText,
                                    onOpenTextFileClick = {
                                        textFileImporter.launch(arrayOf("text/*", "application/json", "*/*"))
                                    },
                                    onLoadSampleClick = viewModel::loadSample,
                                    onPickSingleFile = { mimes -> singleFilePicker.launch(mimes) },
                                    onPickMultiFiles = { mimes -> multiFilePicker.launch(mimes) },
                                    onRemoveFile = onRemoveByUri,
                                    onOptionChanged = viewModel::onOptionChanged,
                                    onRunNow = viewModel::runNow,
                                    onCopyText = handleCopyText,
                                    onExportText = handleExportText,
                                    onShareText = handleShareText,
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it }
                                )
                                "student_studio_pro" -> StudentStudioProPanel(
                                    def = def,
                                    state = state,
                                    textFieldValue = textFieldValue,
                                    onTextFieldValueChange = { next ->
                                        textFieldValue = next
                                        viewModel.onTextInputChanged(next.text)
                                    },
                                    onPasteClick = handlePasteText,
                                    onOpenTextFileClick = {
                                        textFileImporter.launch(arrayOf("text/*", "application/json", "*/*"))
                                    },
                                    onLoadSampleClick = viewModel::loadSample,
                                    onPickSingleFile = { mimes -> singleFilePicker.launch(mimes) },
                                    onPickMultiFiles = { mimes -> multiFilePicker.launch(mimes) },
                                    onRemoveFile = onRemoveByUri,
                                    onOptionChanged = viewModel::onOptionChanged,
                                    onRunNow = viewModel::runNow,
                                    onCopyText = handleCopyText,
                                    onExportText = handleExportText,
                                    onShareText = handleShareText,
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it }
                                )
                                "files_studio_pro" -> FilesSecurityStudioPanel(
                                    def = def,
                                    state = state,
                                    textFieldValue = textFieldValue,
                                    onTextFieldValueChange = { next ->
                                        textFieldValue = next
                                        viewModel.onTextInputChanged(next.text)
                                    },
                                    onPasteClick = handlePasteText,
                                    onOpenTextFileClick = {
                                        textFileImporter.launch(arrayOf("text/*", "application/json", "*/*"))
                                    },
                                    onLoadSampleClick = viewModel::loadSample,
                                    onPickSingleFile = { mimes -> singleFilePicker.launch(mimes) },
                                    onPickMultiFiles = { mimes -> multiFilePicker.launch(mimes) },
                                    onRemoveFile = onRemoveByUri,
                                    onOptionChanged = viewModel::onOptionChanged,
                                    onRunNow = viewModel::runNow,
                                    onCopyText = handleCopyText,
                                    onExportText = handleExportText,
                                    onShareText = handleShareText,
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it }
                                )
                                "util_finance_clock_studio" -> UtilityFinanceClockStudioPanel(
                                    def = def,
                                    state = state,
                                    textFieldValue = textFieldValue,
                                    onTextFieldValueChange = { next ->
                                        textFieldValue = next
                                        viewModel.onTextInputChanged(next.text)
                                    },
                                    onPasteClick = handlePasteText,
                                    onOpenTextFileClick = {
                                        textFileImporter.launch(arrayOf("text/*", "application/json", "*/*"))
                                    },
                                    onLoadSampleClick = viewModel::loadSample,
                                    onPickSingleFile = { mimes -> singleFilePicker.launch(mimes) },
                                    onPickMultiFiles = { mimes -> multiFilePicker.launch(mimes) },
                                    onRemoveFile = onRemoveByUri,
                                    onOptionChanged = viewModel::onOptionChanged,
                                    onRunNow = viewModel::runNow,
                                    onCopyText = handleCopyText,
                                    onExportText = handleExportText,
                                    onShareText = handleShareText,
                                    onSaveFile = handleSaveFile,
                                    onShareFile = handleShareFile,
                                    onViewFile = { inspectedFile = it }
                                )
                            }
                        }
                    }
                }

                def.id == "image_compress" -> {
                    imageCompressToolItems(
                        def = def,
                        state = state,
                        onPickImage = { multiFilePicker.launch(arrayOf("image/*")) },
                        onRemoveFile = viewModel::removeInputFile,
                        onOptionChanged = viewModel::onOptionChanged,
                        onRunNow = viewModel::runNow,
                        onReset = handleReset,
                        onSaveFile = handleSaveFile,
                        onShareFile = handleShareFile,
                        onViewFile = { inspectedFile = it },
                        onSaveAllToNewFolder = handleSaveAllToNewFolder,
                        onDownloadAllAsZip = handleDownloadAllAsZip
                    )
                }

                def.id == "pdf_merge" -> {
                    pdfMergeToolItems(
                        def = def,
                        state = state,
                        onPickPdfs = { multiFilePicker.launch(arrayOf("application/pdf")) },
                        onRemoveFile = viewModel::removeInputFile,
                        onMoveFile = viewModel::moveInputFile,
                        onRunNow = viewModel::runNow,
                        onSaveFile = handleSaveFile,
                        onShareFile = handleShareFile,
                        onViewFile = { inspectedFile = it }
                    )
                }

                def.id in JSON_TOOL_IDS -> {
                    jsonEditorToolItems(
                        def = def,
                        state = state,
                        textFieldValue = textFieldValue,
                        onTextFieldValueChange = { next ->
                            textFieldValue = next
                            viewModel.onTextInputChanged(next.text)
                        },
                        inputFocusRequester = inputFocusRequester,
                        onPasteClick = handlePasteText,
                        onOpenFileClick = {
                            textFileImporter.launch(arrayOf("application/json", "text/*", "*/*"))
                        },
                        onLoadSampleClick = viewModel::loadSample,
                        onOptionChanged = viewModel::onOptionChanged,
                        onRunNow = viewModel::runNow,
                        onJumpToError = handleJumpToError,
                        onCopyOutput = handleCopyText,
                        onExportOutput = handleExportText,
                        onShareOutput = handleShareText
                    )
                }

                def.id in CONVERTER_TOOL_IDS -> {
                    converterToolItems(
                        def = def,
                        state = state,
                        textFieldValue = textFieldValue,
                        onTextFieldValueChange = { next ->
                            textFieldValue = next
                            viewModel.onTextInputChanged(next.text)
                        },
                        inputFocusRequester = inputFocusRequester,
                        targetUnitKey = converterTargetKey,
                        onTargetUnitKeyChange = { converterTargetKey = it },
                        onLoadSampleClick = viewModel::loadSample,
                        onOptionChanged = viewModel::onOptionChanged,
                        onRunNow = viewModel::runNow,
                        onCopyText = handleCopyText
                    )
                }

                else -> {
                    standardToolItems(
                        def = def,
                        state = state,
                        textFieldValue = textFieldValue,
                        onTextFieldValueChange = { next ->
                            textFieldValue = next
                            viewModel.onTextInputChanged(next.text)
                        },
                        inputFocusRequester = inputFocusRequester,
                        onPasteClick = handlePasteText,
                        onOpenTextFileClick = {
                            textFileImporter.launch(arrayOf("text/*", "application/json", "*/*"))
                        },
                        onLoadSampleClick = viewModel::loadSample,
                        onPickSingleFile = { mimes -> singleFilePicker.launch(mimes) },
                        onPickMultiFiles = { mimes -> multiFilePicker.launch(mimes) },
                        onRemoveInputFile = viewModel::removeInputFile,
                        onMoveInputFile = viewModel::moveInputFile,
                        onOptionChanged = viewModel::onOptionChanged,
                        onRunNow = viewModel::runNow,
                        onJumpToError = handleJumpToError,
                        onCopyText = handleCopyText,
                        onExportText = handleExportText,
                        onShareText = handleShareText,
                        onSaveFile = handleSaveFile,
                        onShareFile = handleShareFile,
                        onViewFile = { inspectedFile = it },
                        onSaveAllToNewFolder = handleSaveAllToNewFolder,
                        onDownloadAllAsZip = handleDownloadAllAsZip,
                        onOpenTool = onOpenTool,
                        onShowMessage = showMessage
                    )
                }
            }
        }
    }

    inspectedFile?.let { file ->
        OutputFileViewerDialog(
            file = file,
            onDismiss = { inspectedFile = null },
            onSave = {
                inspectedFile = null
                handleSaveFile(file)
            },
            onShare = { handleShareFile(file) }
        )
    }

    if (showBatchFolderDialog && pendingFolderFiles.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showBatchFolderDialog = false },
            containerColor = colors.surfaceElevated,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            shape = ZeltonTheme.shapes.dialog,
            title = {
                Text(
                    text = if (def.id == "files_zip") "Extract to New Folder" else "Save All to New Folder",
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                    Text(
                        text = "Pick a parent directory next and Zelton will create this new folder and save ${pendingFolderFiles.size} file(s) inside it (preserving subfolders).",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    OutlinedTextField(
                        value = folderNameInput,
                        onValueChange = { folderNameInput = it },
                        singleLine = true,
                        label = { Text("New folder name") },
                        shape = ZeltonTheme.shapes.input,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primaryAccent,
                            unfocusedBorderColor = colors.border,
                            cursorColor = colors.primaryAccent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                ZeltonPrimaryButton(
                    text = "Choose Folder",
                    onClick = {
                        val files = pendingFolderFiles
                        val targetFolder = folderNameInput.trim().ifBlank { "zelton_extracted" }
                        showBatchFolderDialog = false
                        pendingFolderFiles = emptyList()
                        viewModel.prepareBatchFolderExport(files, targetFolder)
                        openBatchFolderTree.launch(null)
                    },
                    leadingIcon = Icons.Rounded.CreateNewFolder
                )
            },
            dismissButton = {
                ZeltonTextButton(
                    text = "Cancel",
                    onClick = {
                        showBatchFolderDialog = false
                        pendingFolderFiles = emptyList()
                    }
                )
            }
        )
    }

    if (showInfoSheet) {
        ModalBottomSheet(
            onDismissRequest = { showInfoSheet = false },
            containerColor = colors.surfaceCard,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = ZeltonSpacing.xl, vertical = ZeltonSpacing.sm)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
            ) {
                Text(def.name, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Text(def.shortDescription, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                if (def.usageGuide.isNotBlank()) {
                    ZeltonCard(elevated = false) {
                        Text("How to use", style = MaterialTheme.typography.titleSmall, color = colors.primaryAccent)
                        Spacer(Modifier.height(4.dp))
                        Text(def.usageGuide, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                    }
                }
                ZeltonCard(elevated = false) {
                    Text("Specifications", style = MaterialTheme.typography.titleSmall, color = colors.primaryAccent)
                    Spacer(Modifier.height(4.dp))
                    Text("Category: ${def.category.displayName}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Text("Input: ${def.inputType.name} → Output: ${def.outputType.name}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    if (def.supportedFormatsLabel.isNotBlank()) {
                        Text(def.supportedFormatsLabel, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    } else if (def.supportedExtensions.isNotEmpty()) {
                        Text("Supported Extensions: ${def.supportedExtensions.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    Text(
                        text = if (def.requiresNetwork) "Optional network features (respects Offline-only mode)" else "100% On-Device · Zero network uploads",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.success
                    )
                }
                if (state.relatedTools.isNotEmpty()) {
                    Text("Related Tools", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    state.relatedTools.forEach { rel ->
                        ZeltonToolCompactRow(
                            title = rel.name,
                            description = rel.shortDescription,
                            categoryId = rel.category.id,
                            onClick = {
                                showInfoSheet = false
                                onOpenTool(rel.id)
                            }
                        )
                    }
                }
                Spacer(Modifier.height(ZeltonSpacing.lg))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ToolHeaderSection(
    def: ToolDefinition,
    offlineOnlyMode: Boolean
) {
    val colors = ZeltonTheme.colors
    Column(
        modifier = Modifier
            .widthIn(max = ZeltonSpacing.toolWidthMax)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
        ) {
            ZeltonCategoryIcon(
                categoryId = def.category.id,
                showContainer = true,
                containerSize = 32.dp,
                size = 18.dp,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
            LocalStatusBadge(
                requiresNetwork = def.requiresNetwork,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
            if (def.requiresNetwork && offlineOnlyMode) {
                OfflineModeBanner(modifier = Modifier.align(Alignment.CenterVertically))
            }
        }
        Text(
            text = def.shortDescription,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textSecondary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.standardToolItems(
    def: ToolDefinition,
    state: ToolScreenState,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    inputFocusRequester: FocusRequester,
    onPasteClick: () -> Unit,
    onOpenTextFileClick: () -> Unit,
    onLoadSampleClick: () -> Unit,
    onPickSingleFile: (Array<String>) -> Unit,
    onPickMultiFiles: (Array<String>) -> Unit,
    onRemoveInputFile: (Int) -> Unit,
    onMoveInputFile: (Int, Int) -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onJumpToError: (Int, Int?) -> Unit,
    onCopyText: (String) -> Unit,
    onExportText: (ToolExecutionResult.TextOutput) -> Unit,
    onShareText: (ToolExecutionResult.TextOutput) -> Unit,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit,
    onSaveAllToNewFolder: (List<GeneratedFile>) -> Unit,
    onDownloadAllAsZip: (List<GeneratedFile>) -> Unit,
    onOpenTool: (String) -> Unit,
    onShowMessage: (String, Boolean) -> Unit
) {
    // Item 1: Input section
    if (def.inputType == ToolInputType.TEXT) {
        item(key = "standard_text_input") {
            val colors = ZeltonTheme.colors
            val haptics = LocalHapticFeedback.current
            ZeltonCard(
                modifier = Modifier
                    .widthIn(max = ZeltonSpacing.toolWidthMax)
                    .fillMaxWidth()
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Input",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    Row(
                        modifier = Modifier.align(Alignment.CenterVertically),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ZeltonTextButton(
                            text = "Paste",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPasteClick()
                            },
                            leadingIcon = Icons.Rounded.ContentPaste
                        )
                        ZeltonTextButton(
                            text = "File",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenTextFileClick()
                            },
                            leadingIcon = Icons.Rounded.FileOpen
                        )
                        if (def.sampleInput != null) {
                            ZeltonTextButton(
                                text = "Sample",
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onLoadSampleClick()
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(ZeltonSpacing.sm))
                OutlinedTextField(
                    value = textFieldValue,
                    onValueChange = onTextFieldValueChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .focusRequester(inputFocusRequester),
                    textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                    placeholder = {
                        Text(
                            text = "Enter or paste input…",
                            style = ZeltonMonoStyle,
                            color = colors.textMuted
                        )
                    },
                    shape = ZeltonTheme.shapes.input,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primaryAccent,
                        unfocusedBorderColor = colors.border,
                        cursorColor = colors.primaryAccent
                    )
                )
            }
        }
    } else if (def.inputType != ToolInputType.NONE) {
        item(key = "standard_file_input") {
            val haptics = LocalHapticFeedback.current
            val mimeFilters = when (def.inputType) {
                ToolInputType.IMAGE, ToolInputType.MULTI_IMAGE -> arrayOf("image/*")
                ToolInputType.PDF, ToolInputType.MULTI_PDF -> arrayOf("application/pdf")
                ToolInputType.AUDIO -> arrayOf("audio/*", "application/ogg")
                ToolInputType.VIDEO -> arrayOf("video/*")
                else -> arrayOf("*/*")
            }
            val isMulti = def.inputType == ToolInputType.MULTI_IMAGE ||
                def.inputType == ToolInputType.MULTI_PDF ||
                def.inputType == ToolInputType.MULTI_FILE ||
                (def.inputType == ToolInputType.FILE && def.id != "files_inspector")

            val pickerItems = state.selectedFiles.mapIndexed { idx, file ->
                val sizeLabel = if (file.sizeBytes >= 0L) SafFileHelper.formatBytes(file.sizeBytes) else "Unknown size"
                ZeltonFileItem(
                    id = "${idx}_${file.uriString}",
                    displayName = file.displayName,
                    metadataText = "${file.mimeType} · $sizeLabel"
                )
            }

            Column(
                modifier = Modifier
                    .widthIn(max = ZeltonSpacing.toolWidthMax)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
            ) {
                ZeltonFilePicker(
                    title = "Input Files",
                    files = pickerItems,
                    isMulti = isMulti,
                    emptyHint = "No file selected yet. Files stay on this device.",
                    onPickFiles = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (isMulti) onPickMultiFiles(mimeFilters)
                        else onPickSingleFile(mimeFilters)
                    },
                    onRemoveFile = { idx ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onRemoveInputFile(idx)
                    },
                    onMoveFile = if (isMulti) {
                        { from, to ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMoveInputFile(from, to)
                        }
                    } else null
                )

                val singleImage = state.selectedFiles.firstOrNull()
                if (singleImage != null && def.inputType == ToolInputType.IMAGE) {
                    val colors = ZeltonTheme.colors
                    AsyncImage(
                        model = Uri.parse(singleImage.uriString),
                        contentDescription = singleImage.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(ZeltonTheme.shapes.input)
                            .background(colors.surfaceCard)
                    )
                }
            }
        }
    }

    // Options Section
    if (def.options.isNotEmpty()) {
        item(key = "standard_options") {
            val colors = ZeltonTheme.colors
            val haptics = LocalHapticFeedback.current
            ZeltonCard(
                modifier = Modifier
                    .widthIn(max = ZeltonSpacing.toolWidthMax)
                    .fillMaxWidth()
            ) {
                Text(
                    text = "Options",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(ZeltonSpacing.md))
                Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
                    def.options.forEach { opt ->
                        when (opt) {
                            is ToolOption.SelectOption -> {
                                val current = state.options[opt.key] ?: opt.defaultValue
                                Column {
                                    Text(
                                        text = opt.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.textSecondary
                                    )
                                    Spacer(Modifier.height(ZeltonSpacing.sm))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                                    ) {
                                        opt.choices.forEach { choice ->
                                            ZeltonCategoryChip(
                                                label = choice,
                                                selected = current == choice,
                                                onClick = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onOptionChanged(opt.key, choice)
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            is ToolOption.ToggleOption -> {
                                val checked = state.options[opt.key]?.toBooleanStrictOrNull() ?: opt.defaultValue
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .toggleable(
                                            value = checked,
                                            role = Role.Switch,
                                            onValueChange = { next ->
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOptionChanged(opt.key, next.toString())
                                            }
                                        )
                                        .padding(vertical = ZeltonSpacing.xs),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = opt.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colors.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(ZeltonSpacing.md))
                                    Switch(
                                        checked = checked,
                                        onCheckedChange = null,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = colors.onPrimaryAccent,
                                            checkedTrackColor = colors.primaryAccent
                                        )
                                    )
                                }
                            }

                            is ToolOption.SliderOption -> {
                                val value = state.options[opt.key]?.toFloatOrNull() ?: opt.defaultValue
                                ZeltonSlider(
                                    label = opt.label,
                                    value = value,
                                    onValueChange = { next ->
                                        val formatted = if (opt.step >= 1f) {
                                            next.roundToInt().toString()
                                        } else {
                                            next.toString()
                                        }
                                        onOptionChanged(opt.key, formatted)
                                    },
                                    valueRange = opt.min..opt.max,
                                    step = opt.step,
                                    unit = opt.unit
                                )
                            }

                            is ToolOption.TextOption -> {
                                val value = state.options[opt.key] ?: opt.defaultValue
                                OutlinedTextField(
                                    value = value,
                                    onValueChange = { onOptionChanged(opt.key, it) },
                                    label = { Text(opt.label) },
                                    placeholder = { Text(opt.placeholder) },
                                    modifier = Modifier.fillMaxWidth(),
                                    textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                                    singleLine = !opt.multiline,
                                    minLines = if (opt.multiline) 3 else 1,
                                    maxLines = if (opt.multiline) 6 else 1,
                                    shape = ZeltonTheme.shapes.input,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = colors.primaryAccent,
                                        unfocusedBorderColor = colors.border,
                                        cursorColor = colors.primaryAccent
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Primary Action Bar
    item(key = "standard_action") {
        val haptics = LocalHapticFeedback.current
        val keyboard = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current
        ZeltonPrimaryButton(
            text = def.actionLabel,
            onClick = {
                focusManager.clearFocus()
                keyboard?.hide()
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onRunNow()
            },
            enabled = !state.isRunning,
            isLoading = state.isRunning,
            leadingIcon = Icons.Rounded.PlayArrow,
            modifier = Modifier
                .widthIn(max = ZeltonSpacing.toolWidthMax)
                .fillMaxWidth()
        )
    }

    if (state.isRunning) {
        item(key = "standard_loading") {
            val isHeavyMedia = def.inputType in setOf(
                ToolInputType.AUDIO,
                ToolInputType.VIDEO,
                ToolInputType.PDF,
                ToolInputType.MULTI_PDF,
                ToolInputType.IMAGE,
                ToolInputType.MULTI_IMAGE
            )
            if (isHeavyMedia) {
                ZeltonLoadingState(
                    title = "Processing ${def.name}…",
                    subtitle = state.progressMessage.ifBlank { "Working locally on-device" },
                    progress = state.progress,
                    modifier = Modifier
                        .widthIn(max = ZeltonSpacing.toolWidthMax)
                        .fillMaxWidth()
                )
            } else {
                ZeltonLoadingIndicator(
                    message = state.progressMessage.ifBlank { "Processing…" },
                    progress = state.progress,
                    modifier = Modifier
                        .widthIn(max = ZeltonSpacing.toolWidthMax)
                        .fillMaxWidth()
                )
            }
        }
    }

    // Output / Error Display
    when (val res = state.result) {
        is ToolExecutionResult.Error -> {
            item(key = "standard_error") {
                ZeltonErrorBanner(
                    message = res.message,
                    line = res.line,
                    column = res.column,
                    modifier = Modifier
                        .widthIn(max = ZeltonSpacing.toolWidthMax)
                        .fillMaxWidth(),
                    onJumpToError = if (res.line != null && def.inputType == ToolInputType.TEXT) {
                        { onJumpToError(res.line!!, res.column) }
                    } else null
                )
            }
        }

        is ToolExecutionResult.TextOutput -> {
            if (res.stats.isNotEmpty()) {
                item(key = "standard_text_stats") {
                    StatSummaryStrip(
                        stats = res.stats,
                        modifier = Modifier.widthIn(max = ZeltonSpacing.toolWidthMax)
                    )
                }
            }
            item(key = "standard_text_output") {
                val colors = ZeltonTheme.colors
                val haptics = LocalHapticFeedback.current
                ZeltonCard(
                    modifier = Modifier
                        .widthIn(max = ZeltonSpacing.toolWidthMax)
                        .fillMaxWidth(),
                    elevated = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BeeMascot(
                                state = BeeState.SUCCESS,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(ZeltonSpacing.xs))
                            Text(
                                text = "Output",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                        }
                        Row {
                            IconButton(onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCopyText(res.text)
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy",
                                    tint = colors.primaryAccent
                                )
                            }
                            IconButton(onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onExportText(res)
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Export",
                                    tint = colors.textSecondary
                                )
                            }
                            IconButton(onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onShareText(res)
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share",
                                    tint = colors.textSecondary
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Surface(
                        shape = ZeltonTheme.shapes.input,
                        color = colors.backgroundSecondary,
                        border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
                    ) {
                        Text(
                            text = res.text,
                            style = ZeltonMonoStyle.copy(color = colors.textPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(ZeltonSpacing.md)
                        )
                    }
                    if (!res.secondaryPreview.isNullOrBlank()) {
                        Spacer(Modifier.height(ZeltonSpacing.sm))
                        Text(
                            text = res.secondaryPreview.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    val showSmartCard = remember(res.text) {
                        val trimmed = res.text.trim()
                        val hasStructuredPrefix = trimmed.startsWith("WIFI:", ignoreCase = true) ||
                            trimmed.startsWith("BEGIN:VCARD", ignoreCase = true) ||
                            trimmed.startsWith("upi://", ignoreCase = true) ||
                            trimmed.startsWith("mailto:", ignoreCase = true) ||
                            trimmed.startsWith("tel:", ignoreCase = true) ||
                            trimmed.startsWith("smsto:", ignoreCase = true) ||
                            trimmed.startsWith("sms:", ignoreCase = true) ||
                            trimmed.startsWith("geo:", ignoreCase = true)
                        val parsed = SmartPayloadParser.parse(res.text)
                        hasStructuredPrefix ||
                            parsed is SmartPayloadParser.ParsedPayload.Url ||
                            parsed is SmartPayloadParser.ParsedPayload.JsonPayload ||
                            SmartPayloadParser.extractUrls(res.text).isNotEmpty()
                    }
                    if (showSmartCard) {
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        SmartPayloadActionCard(
                            rawText = res.text,
                            onOpenTool = onOpenTool,
                            onShowMessage = onShowMessage
                        )
                    }
                }
            }
        }

        is ToolExecutionResult.FileOutput -> {
            if (res.stats.isNotEmpty()) {
                item(key = "standard_file_stats") {
                    StatSummaryStrip(
                        stats = res.stats,
                        modifier = Modifier.widthIn(max = ZeltonSpacing.toolWidthMax)
                    )
                }
            }
            item(key = "standard_file_output_header") {
                val colors = ZeltonTheme.colors
                ZeltonCard(
                    modifier = Modifier
                        .widthIn(max = ZeltonSpacing.toolWidthMax)
                        .fillMaxWidth(),
                    elevated = true
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BeeMascot(
                            state = BeeState.SUCCESS,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(ZeltonSpacing.xs))
                        Text(
                            text = res.message.ifBlank { "Output ready" },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                    }
                    if (res.files.size > 1 || (def.id == "files_zip" && state.options["mode"] == "Extract ZIP" && res.files.isNotEmpty())) {
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                            ZeltonPrimaryButton(
                                text = if (def.id == "files_zip") {
                                    "Extract to New Folder (${res.files.size})"
                                } else {
                                    "Save All to New Folder (${res.files.size})"
                                },
                                onClick = { onSaveAllToNewFolder(res.files) },
                                leadingIcon = Icons.Rounded.CreateNewFolder,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (res.files.size > 1) {
                                ZeltonOutlinedButton(
                                    text = "Download All as ZIP (${res.files.size})",
                                    onClick = { onDownloadAllAsZip(res.files) },
                                    leadingIcon = Icons.Rounded.FolderZip,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    if (res.files.size == 1) {
                        val file = res.files.first()
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        StandardFileOutputItemBody(
                            file = file,
                            onSave = { onSaveFile(file) },
                            onShare = { onShareFile(file) },
                            onView = { onViewFile(file) }
                        )
                    }
                }
            }
            if (res.files.size > 1) {
                items(
                    count = res.files.size,
                    key = { idx -> "standard_file_${idx}_${res.files[idx].filePath}" }
                ) { idx ->
                    val file = res.files[idx]
                    ZeltonCard(
                        modifier = Modifier
                            .widthIn(max = ZeltonSpacing.toolWidthMax)
                            .fillMaxWidth(),
                        elevated = true
                    ) {
                        StandardFileOutputItemBody(
                            file = file,
                            onSave = { onSaveFile(file) },
                            onShare = { onShareFile(file) },
                            onView = { onViewFile(file) }
                        )
                    }
                }
            }
        }

        null -> Unit
    }
}

@Composable
private fun StandardFileOutputItemBody(
    file: GeneratedFile,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onView: () -> Unit
) {
    val colors = ZeltonTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
        when {
            file.mimeType.startsWith("image/") -> {
                AsyncImage(
                    model = File(file.filePath),
                    contentDescription = file.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(ZeltonTheme.shapes.input)
                        .background(colors.backgroundSecondary)
                        .clickable(onClick = onView)
                )
            }
            file.mimeType.startsWith("audio/") -> {
                AudioOutputPreviewCard(file = file)
            }
            file.mimeType.startsWith("video/") -> {
                VideoOutputPreviewCard(file = file)
            }
            file.mimeType == "application/pdf" -> {
                PdfOutputPreviewCard(
                    file = file,
                    onClick = onView
                )
            }
        }
        FileOutputActionRow(
            file = file,
            onSave = onSave,
            onShare = onShare,
            onView = onView
        )
    }
}

private fun computeOffset(text: String, targetLine: Int, targetCol: Int): Int {
    var line = 1
    var idx = 0
    while (idx < text.length && line < targetLine) {
        if (text[idx] == '\n') line++
        idx++
    }
    return (idx + (targetCol - 1).coerceAtLeast(0)).coerceIn(0, text.length)
}
