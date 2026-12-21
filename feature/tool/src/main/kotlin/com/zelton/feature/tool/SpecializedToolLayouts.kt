package com.zelton.feature.tool

import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.zelton.core.io.SafFileHelper
import com.zelton.designsystem.color.ZeltonExtendedColors
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonCategoryChip
import com.zelton.designsystem.components.ZeltonCategoryIcon
import com.zelton.designsystem.components.ZeltonErrorBanner
import com.zelton.designsystem.components.ZeltonFileItem
import com.zelton.designsystem.components.ZeltonFilePicker
import com.zelton.designsystem.components.ZeltonLoadingState
import com.zelton.designsystem.components.ZeltonOutlinedButton
import com.zelton.designsystem.components.ZeltonPrimaryButton
import com.zelton.designsystem.components.ZeltonSecondaryButton
import com.zelton.designsystem.components.ZeltonSlider
import com.zelton.designsystem.components.ZeltonTextButton
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.designsystem.typography.ZeltonMonoStyle
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ToolOption
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

internal val JSON_TOOL_IDS = setOf(
    "dev_json_format",
    "dev_json_validate",
    "dev_json_minify"
)

internal val CONVERTER_TOOL_IDS = setOf(
    "util_unit",
    "util_temperature",
    "util_currency"
)

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.imageCompressToolItems(
    def: ToolDefinition,
    state: ToolScreenState,
    onPickImage: () -> Unit,
    onRemoveFile: (Int) -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onReset: () -> Unit,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit,
    onSaveAllToNewFolder: (List<GeneratedFile>) -> Unit,
    onDownloadAllAsZip: (List<GeneratedFile>) -> Unit
) {
    // Item 1: Prominent drop/pick area + visual preview or multi-image batch queue
    item(key = "image_compress_input") {
        val colors = ZeltonTheme.colors
        val haptics = LocalHapticFeedback.current
        val selectedFile = state.selectedFiles.firstOrNull()
        val dims = rememberImageDimensions(selectedFile?.uriString)

        ZeltonCard(
            modifier = Modifier
                .widthIn(max = ZeltonSpacing.toolWidthMax)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (state.selectedFiles.size > 1) "Source Images (${state.selectedFiles.size})" else "Source Image",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                if (selectedFile != null) {
                    ZeltonTextButton(
                        text = "Add Images",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPickImage()
                        },
                        leadingIcon = Icons.Rounded.FileOpen
                    )
                }
            }

            Spacer(Modifier.height(ZeltonSpacing.sm))

            if (selectedFile == null) {
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPickImage()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = ZeltonTheme.shapes.input,
                    color = colors.surfaceElevated,
                    contentColor = colors.textPrimary,
                    border = BorderStroke(
                        ZeltonSpacing.borderWidth,
                        colors.primaryAccent.copy(alpha = 0.45f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = ZeltonSpacing.xxl, horizontal = ZeltonSpacing.lg),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        ZeltonCategoryIcon(
                            categoryId = "image",
                            showContainer = true,
                            containerSize = 48.dp,
                            size = 24.dp
                        )
                        Text(
                            text = "Tap to pick one or more images from this device",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Supports JPG, PNG & WebP · Batch ready · 100% local",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(ZeltonSpacing.xs))
                        ZeltonPrimaryButton(
                            text = "Choose Images",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPickImage()
                            },
                            leadingIcon = Icons.Rounded.AddPhotoAlternate
                        )
                    }
                }
            } else if (state.selectedFiles.size == 1) {
                AsyncImage(
                    model = Uri.parse(selectedFile.uriString),
                    contentDescription = selectedFile.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(ZeltonTheme.shapes.input)
                        .background(colors.surfaceElevated)
                )
                Spacer(Modifier.height(ZeltonSpacing.md))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedFile.displayName,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val infoParts = buildList {
                            dims?.let { add("${it.width}×${it.height}") }
                            if (selectedFile.sizeBytes >= 0L) {
                                add(SafFileHelper.formatBytes(selectedFile.sizeBytes))
                            }
                            add(selectedFile.mimeType)
                        }
                        Text(
                            text = infoParts.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    ZeltonTextButton(
                        text = "Remove",
                        onClick = { onRemoveFile(0) }
                    )
                }
            } else {
                val queueItems = state.selectedFiles.mapIndexed { idx, file ->
                    val sz = if (file.sizeBytes >= 0L) SafFileHelper.formatBytes(file.sizeBytes) else "Unknown size"
                    ZeltonFileItem(
                        id = "${idx}_${file.uriString}",
                        displayName = file.displayName,
                        metadataText = "${file.mimeType} · $sz"
                    )
                }
                ZeltonFilePicker(
                    title = "Batch Queue (${queueItems.size})",
                    files = queueItems,
                    isMulti = true,
                    emptyHint = "",
                    onPickFiles = onPickImage,
                    onRemoveFile = onRemoveFile
                )
            }
        }
    }

    // Item 2: Format selector chips + Quality slider + Action
    item(key = "image_compress_controls") {
        val colors = ZeltonTheme.colors
        val haptics = LocalHapticFeedback.current
        val keyboard = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current
        val formatOption = def.options.filterIsInstance<ToolOption.SelectOption>().firstOrNull { it.key == "format" }
        val qualityOption = def.options.filterIsInstance<ToolOption.SliderOption>().firstOrNull { it.key == "quality" }

        ZeltonCard(
            modifier = Modifier
                .widthIn(max = ZeltonSpacing.toolWidthMax)
                .fillMaxWidth()
        ) {
            Text(
                text = "Compression Settings",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            if (formatOption != null) {
                Spacer(Modifier.height(ZeltonSpacing.md))
                val currentFormat = state.options[formatOption.key] ?: formatOption.defaultValue
                Text(
                    text = formatOption.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(ZeltonSpacing.sm))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    formatOption.choices.forEach { choice ->
                        ZeltonCategoryChip(
                            label = choice,
                            selected = currentFormat == choice,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOptionChanged(formatOption.key, choice)
                            }
                        )
                    }
                }
            }
            if (qualityOption != null) {
                Spacer(Modifier.height(ZeltonSpacing.md))
                val qualityVal = state.options[qualityOption.key]?.toFloatOrNull() ?: qualityOption.defaultValue
                ZeltonSlider(
                    label = qualityOption.label,
                    value = qualityVal,
                    onValueChange = { next ->
                        onOptionChanged(qualityOption.key, next.roundToInt().toString())
                    },
                    valueRange = qualityOption.min..qualityOption.max,
                    step = qualityOption.step,
                    unit = qualityOption.unit
                )
            }
            Spacer(Modifier.height(ZeltonSpacing.md))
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
                leadingIcon = Icons.Rounded.Compress,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (state.isRunning) {
        item(key = "image_compress_loading") {
            ZeltonLoadingState(
                title = "Compressing image…",
                subtitle = state.progressMessage.ifBlank { "Encoding on-device" },
                progress = state.progress,
                modifier = Modifier
                    .widthIn(max = ZeltonSpacing.toolWidthMax)
                    .fillMaxWidth()
            )
        }
    }

    // Item 3: Result / Before-After comparison
    when (val res = state.result) {
        is ToolExecutionResult.Error -> {
            item(key = "image_compress_error") {
                ZeltonErrorBanner(
                    message = res.message,
                    line = res.line,
                    column = res.column,
                    modifier = Modifier
                        .widthIn(max = ZeltonSpacing.toolWidthMax)
                        .fillMaxWidth()
                )
            }
        }
        is ToolExecutionResult.FileOutput -> {
            if (res.files.size == 1) {
                val outFile = res.files.first()
                item(key = "image_compress_comparison") {
                    ImageCompressComparisonCard(
                        selectedOriginalUri = state.selectedFiles.firstOrNull()?.uriString,
                        originalBytes = state.selectedFiles.firstOrNull()?.sizeBytes ?: -1L,
                        outputFile = outFile,
                        result = res,
                        onSave = { onSaveFile(outFile) },
                        onShare = { onShareFile(outFile) },
                        onView = { onViewFile(outFile) },
                        onReset = onReset
                    )
                }
            } else if (res.files.size > 1) {
                item(key = "image_compress_batch_summary") {
                    val colors = ZeltonTheme.colors
                    ZeltonCard(
                        modifier = Modifier
                            .widthIn(max = ZeltonSpacing.toolWidthMax)
                            .fillMaxWidth(),
                        elevated = true
                    ) {
                        Text(
                            text = res.message.ifBlank { "Compressed ${res.files.size} images" },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        if (res.stats.isNotEmpty()) {
                            Spacer(Modifier.height(ZeltonSpacing.sm))
                            StatSummaryStrip(stats = res.stats)
                        }
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                            ZeltonPrimaryButton(
                                text = "Save All to New Folder (${res.files.size})",
                                onClick = { onSaveAllToNewFolder(res.files) },
                                leadingIcon = Icons.Rounded.CreateNewFolder,
                                modifier = Modifier.fillMaxWidth()
                            )
                            ZeltonOutlinedButton(
                                text = "Download All as ZIP (${res.files.size})",
                                onClick = { onDownloadAllAsZip(res.files) },
                                leadingIcon = Icons.Rounded.FolderZip,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                items(
                    count = res.files.size,
                    key = { idx -> "compress_batch_${idx}_${res.files[idx].filePath}" }
                ) { idx ->
                    val outFile = res.files[idx]
                    ZeltonCard(
                        modifier = Modifier
                            .widthIn(max = ZeltonSpacing.toolWidthMax)
                            .fillMaxWidth(),
                        elevated = true
                    ) {
                        FileOutputActionRow(
                            file = outFile,
                            onSave = { onSaveFile(outFile) },
                            onShare = { onShareFile(outFile) },
                            onView = { onViewFile(outFile) }
                        )
                    }
                }
            }
        }
        else -> Unit
    }
}

@Composable
private fun ImageCompressComparisonCard(
    selectedOriginalUri: String?,
    originalBytes: Long,
    outputFile: GeneratedFile,
    result: ToolExecutionResult.FileOutput,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onView: () -> Unit,
    onReset: () -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    var showOriginal by rememberSaveable(outputFile.filePath) { mutableStateOf(false) }

    val deltaBytes = if (originalBytes > 0L) originalBytes - outputFile.sizeBytes else 0L
    val savedPct = if (originalBytes > 0L) {
        ((deltaBytes * 100.0) / originalBytes).roundToInt()
    } else {
        null
    }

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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.message.ifBlank { "Compression Complete" },
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                if (originalBytes > 0L) {
                    val deltaLabel = if (deltaBytes >= 0L) {
                        "-${SafFileHelper.formatBytes(deltaBytes)}"
                    } else {
                        "+${SafFileHelper.formatBytes(abs(deltaBytes))}"
                    }
                    Text(
                        text = "${SafFileHelper.formatBytes(originalBytes)} → ${SafFileHelper.formatBytes(outputFile.sizeBytes)} ($deltaLabel)",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
            }
            if (savedPct != null) {
                val isPositiveSavings = savedPct >= 0
                Surface(
                    shape = ZeltonTheme.shapes.pill,
                    color = if (isPositiveSavings) colors.successContainer else colors.warningContainer,
                    contentColor = if (isPositiveSavings) colors.success else colors.warning
                ) {
                    Text(
                        text = if (isPositiveSavings) "${savedPct}% smaller" else "${abs(savedPct)}% larger",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.xs)
                    )
                }
            }
        }

        Spacer(Modifier.height(ZeltonSpacing.md))

        if (selectedOriginalUri != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZeltonCategoryChip(
                    label = "Compressed (${SafFileHelper.formatBytes(outputFile.sizeBytes)})",
                    selected = !showOriginal,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showOriginal = false
                    }
                )
                ZeltonCategoryChip(
                    label = if (originalBytes > 0L) "Original (${SafFileHelper.formatBytes(originalBytes)})" else "Original",
                    selected = showOriginal,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showOriginal = true
                    }
                )
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
        }

        val previewModel: Any = if (showOriginal && selectedOriginalUri != null) {
            Uri.parse(selectedOriginalUri)
        } else {
            File(outputFile.filePath)
        }
        AsyncImage(
            model = previewModel,
            contentDescription = if (showOriginal) "Original image preview" else outputFile.displayName,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(ZeltonTheme.shapes.input)
                .background(colors.backgroundSecondary)
                .clickable(onClick = onView)
        )

        if (result.stats.isNotEmpty()) {
            Spacer(Modifier.height(ZeltonSpacing.md))
            StatSummaryStrip(stats = result.stats)
        }

        Spacer(Modifier.height(ZeltonSpacing.md))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZeltonSecondaryButton(
                text = "View",
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onView()
                },
                leadingIcon = Icons.Rounded.Visibility,
                modifier = Modifier.weight(1f)
            )
            ZeltonOutlinedButton(
                text = "Save",
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSave()
                },
                leadingIcon = Icons.Rounded.Download,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onShare()
            }) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = "Share ${outputFile.displayName}",
                    tint = colors.primaryAccent
                )
            }
        }
        Spacer(Modifier.height(ZeltonSpacing.xs))
        ZeltonTextButton(
            text = "Reset",
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onReset()
            },
            leadingIcon = Icons.Rounded.Refresh,
            modifier = Modifier.align(Alignment.End)
        )
    }
}

internal fun LazyListScope.pdfMergeToolItems(
    def: ToolDefinition,
    state: ToolScreenState,
    onPickPdfs: () -> Unit,
    onRemoveFile: (Int) -> Unit,
    onMoveFile: (Int, Int) -> Unit,
    onRunNow: () -> Unit,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit
) {
    // Item 1: Multi-file ZeltonFilePicker with page count & size metadata
    item(key = "pdf_merge_picker") {
        val haptics = LocalHapticFeedback.current
        val pageCounts = state.selectedFiles.map { file ->
            rememberPdfPageCount(file.uriString)
        }
        val items = state.selectedFiles.mapIndexed { idx, file ->
            val pages = pageCounts[idx]
            val pageText = when {
                pages != null -> " · $pages ${if (pages == 1) "page" else "pages"}"
                else -> ""
            }
            val sizeText = if (file.sizeBytes >= 0L) SafFileHelper.formatBytes(file.sizeBytes) else "Unknown size"
            ZeltonFileItem(
                id = "${idx}_${file.uriString}",
                displayName = "${idx + 1}. ${file.displayName}",
                metadataText = "$sizeText$pageText"
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = ZeltonSpacing.toolWidthMax)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
        ) {
            ZeltonFilePicker(
                title = "PDF Queue (${state.selectedFiles.size})",
                files = items,
                isMulti = true,
                emptyHint = "Add 2 or more PDF documents, then use the arrows to set merge order.",
                onPickFiles = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPickPdfs()
                },
                onRemoveFile = { idx ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRemoveFile(idx)
                },
                onMoveFile = { from, to ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onMoveFile(from, to)
                },
                pickButtonLabel = "Add PDFs"
            )

            if (state.selectedFiles.isNotEmpty()) {
                val totalKnownPages = pageCounts.filterNotNull().sum()
                val totalBytes = state.selectedFiles.sumOf { it.sizeBytes.coerceAtLeast(0L) }
                val colors = ZeltonTheme.colors
                ZeltonCard(elevated = false) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${state.selectedFiles.size} file(s) queued",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        val summary = buildList {
                            if (totalKnownPages > 0) add("$totalKnownPages pages")
                            if (totalBytes > 0L) add(SafFileHelper.formatBytes(totalBytes))
                        }.joinToString(" · ")
                        if (summary.isNotBlank()) {
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primaryAccent
                            )
                        }
                    }
                    if (state.selectedFiles.size < 2) {
                        Spacer(Modifier.height(ZeltonSpacing.xs))
                        Text(
                            text = "Add at least one more PDF to merge.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }
    }

    // Item 2: Merge CTA
    item(key = "pdf_merge_action") {
        val haptics = LocalHapticFeedback.current
        ZeltonPrimaryButton(
            text = def.actionLabel,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onRunNow()
            },
            enabled = !state.isRunning,
            isLoading = state.isRunning,
            leadingIcon = Icons.Rounded.PictureAsPdf,
            modifier = Modifier
                .widthIn(max = ZeltonSpacing.toolWidthMax)
                .fillMaxWidth()
        )
    }

    if (state.isRunning) {
        item(key = "pdf_merge_loading") {
            ZeltonLoadingState(
                title = "Merging PDF documents…",
                subtitle = state.progressMessage.ifBlank { "Combining pages locally" },
                progress = state.progress,
                modifier = Modifier
                    .widthIn(max = ZeltonSpacing.toolWidthMax)
                    .fillMaxWidth()
            )
        }
    }

    when (val res = state.result) {
        is ToolExecutionResult.Error -> {
            item(key = "pdf_merge_error") {
                ZeltonErrorBanner(
                    message = res.message,
                    line = res.line,
                    column = res.column,
                    modifier = Modifier
                        .widthIn(max = ZeltonSpacing.toolWidthMax)
                        .fillMaxWidth()
                )
            }
        }
        is ToolExecutionResult.FileOutput -> {
            if (res.stats.isNotEmpty()) {
                item(key = "pdf_merge_stats") {
                    StatSummaryStrip(
                        stats = res.stats,
                        modifier = Modifier.widthIn(max = ZeltonSpacing.toolWidthMax)
                    )
                }
            }
            item(key = "pdf_merge_output") {
                val colors = ZeltonTheme.colors
                ZeltonCard(
                    modifier = Modifier
                        .widthIn(max = ZeltonSpacing.toolWidthMax)
                        .fillMaxWidth(),
                    elevated = true
                ) {
                    Text(
                        text = res.message.ifBlank { "Merged PDF Ready" },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
                        res.files.forEach { file ->
                            PdfOutputPreviewCard(
                                file = file,
                                onClick = { onViewFile(file) }
                            )
                            FileOutputActionRow(
                                file = file,
                                onSave = { onSaveFile(file) },
                                onShare = { onShareFile(file) },
                                onView = { onViewFile(file) }
                            )
                        }
                    }
                }
            }
        }
        else -> Unit
    }
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.jsonEditorToolItems(
    def: ToolDefinition,
    state: ToolScreenState,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    inputFocusRequester: FocusRequester,
    onPasteClick: () -> Unit,
    onOpenFileClick: () -> Unit,
    onLoadSampleClick: () -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onJumpToError: (Int, Int?) -> Unit,
    onCopyOutput: (String) -> Unit,
    onExportOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit
) {
    // Item 1: Monospace JSON Code Editor with line number gutter & syntax highlighting
    item(key = "json_editor_input") {
        val colors = ZeltonTheme.colors
        val haptics = LocalHapticFeedback.current
        val errorLine = (state.result as? ToolExecutionResult.Error)?.line
        val editorScroll = rememberScrollState()
        val lineCount = remember(textFieldValue.text) {
            (textFieldValue.text.count { it == '\n' } + 1).coerceAtLeast(1)
        }
        val syntaxTransformation = remember(colors) { JsonSyntaxVisualTransformation(colors) }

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
                Row(
                    modifier = Modifier.align(Alignment.CenterVertically),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = null,
                        tint = colors.primaryAccent,
                        modifier = Modifier.size(ZeltonSpacing.iconSm)
                    )
                    Text(
                        text = "JSON Input",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                }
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
                            onOpenFileClick()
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

            if (def.id == "dev_json_format") {
                Spacer(Modifier.height(ZeltonSpacing.sm))
                val currentIndent = state.options["indent"] ?: "2 spaces"
                val sortKeys = state.options["sortKeys"]?.toBooleanStrictOrNull() ?: false
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    ZeltonCategoryChip(
                        label = "Format (2sp)",
                        selected = currentIndent == "2 spaces",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOptionChanged("indent", "2 spaces")
                            onRunNow()
                        }
                    )
                    ZeltonCategoryChip(
                        label = "4 spaces",
                        selected = currentIndent == "4 spaces",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOptionChanged("indent", "4 spaces")
                            onRunNow()
                        }
                    )
                    ZeltonCategoryChip(
                        label = "Tab",
                        selected = currentIndent == "Tab",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOptionChanged("indent", "Tab")
                            onRunNow()
                        }
                    )
                    ZeltonCategoryChip(
                        label = "Minify",
                        selected = currentIndent == "Minify",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOptionChanged("indent", "Minify")
                            onRunNow()
                        }
                    )
                    ZeltonCategoryChip(
                        label = "Sort Keys",
                        selected = sortKeys,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOptionChanged("sortKeys", (!sortKeys).toString())
                            onRunNow()
                        }
                    )
                }
            }

            Spacer(Modifier.height(ZeltonSpacing.md))

            Surface(
                shape = ZeltonTheme.shapes.input,
                color = colors.backgroundSecondary,
                border = BorderStroke(
                    ZeltonSpacing.borderWidth,
                    if (errorLine != null) colors.error.copy(alpha = 0.65f) else colors.border
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 200.dp, max = 300.dp)
                        .verticalScroll(editorScroll)
                ) {
                    // Line number gutter
                    Column(
                        modifier = Modifier
                            .background(colors.surfaceElevated.copy(alpha = 0.7f))
                            .padding(horizontal = ZeltonSpacing.sm, vertical = 16.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        for (lineNum in 1..lineCount) {
                            val isErr = errorLine == lineNum
                            Text(
                                text = lineNum.toString(),
                                style = ZeltonMonoStyle,
                                color = if (isErr) colors.error else colors.textMuted,
                                fontWeight = if (isErr) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }

                    OutlinedTextField(
                        value = textFieldValue,
                        onValueChange = onTextFieldValueChange,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(inputFocusRequester),
                        textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                        placeholder = {
                            Text(
                                text = "Enter or paste input…",
                                style = ZeltonMonoStyle,
                                color = colors.textMuted
                            )
                        },
                        visualTransformation = syntaxTransformation,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            errorBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            cursorColor = colors.primaryAccent
                        )
                    )
                }
            }

            Spacer(Modifier.height(ZeltonSpacing.md))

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
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    // Inline error banner with Go to error jump
    val currentResult = state.result
    if (currentResult is ToolExecutionResult.Error) {
        item(key = "json_editor_error") {
            ZeltonErrorBanner(
                message = currentResult.message,
                line = currentResult.line,
                column = currentResult.column,
                onJumpToError = currentResult.line?.let { errLine ->
                    { onJumpToError(errLine, currentResult.column) }
                },
                modifier = Modifier
                    .widthIn(max = ZeltonSpacing.toolWidthMax)
                    .fillMaxWidth()
            )
        }
    } else if (currentResult is ToolExecutionResult.TextOutput) {
        if (currentResult.stats.isNotEmpty()) {
            item(key = "json_editor_stats") {
                StatSummaryStrip(
                    stats = currentResult.stats,
                    modifier = Modifier.widthIn(max = ZeltonSpacing.toolWidthMax)
                )
            }
        }
        item(key = "json_editor_output") {
            val colors = ZeltonTheme.colors
            val haptics = LocalHapticFeedback.current
            val highlightedOutput = remember(currentResult.text, colors) {
                highlightJsonSyntax(currentResult.text, colors)
            }
            val outLines = remember(currentResult.text) {
                currentResult.text.split('\n')
            }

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
                    Text(
                        text = "Output",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Row {
                        IconButton(onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCopyOutput(currentResult.text)
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy",
                                tint = colors.primaryAccent
                            )
                        }
                        IconButton(onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onExportOutput(currentResult)
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "Export",
                                tint = colors.textSecondary
                            )
                        }
                        IconButton(onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onShareOutput(currentResult)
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = ZeltonSpacing.md)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(horizontal = ZeltonSpacing.sm),
                            horizontalAlignment = Alignment.End
                        ) {
                            val displayLines = outLines.size.coerceAtMost(500)
                            for (idx in 1..displayLines) {
                                Text(
                                    text = idx.toString(),
                                    style = ZeltonMonoStyle,
                                    color = colors.textMuted
                                )
                            }
                        }
                        Text(
                            text = highlightedOutput,
                            style = ZeltonMonoStyle.copy(color = colors.textPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = ZeltonSpacing.md)
                        )
                    }
                }
            }
        }
    }
}

private class JsonSyntaxVisualTransformation(
    private val colors: ZeltonExtendedColors
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        return TransformedText(
            text = highlightJsonSyntax(text.text, colors),
            offsetMapping = OffsetMapping.Identity
        )
    }
}

internal fun highlightJsonSyntax(source: String, colors: ZeltonExtendedColors): AnnotatedString {
    if (source.isEmpty()) return AnnotatedString("")
    return buildAnnotatedString {
        append(source)
        val n = source.length
        var i = 0
        while (i < n) {
            val ch = source[i]
            when {
                ch == '"' -> {
                    val start = i
                    i++
                    while (i < n) {
                        val c = source[i]
                        if (c == '\\') {
                            i += 2
                        } else if (c == '"') {
                            i++
                            break
                        } else {
                            i++
                        }
                    }
                    val end = i.coerceAtMost(n)
                    var look = end
                    while (look < n && source[look].isWhitespace()) look++
                    val isKey = look < n && source[look] == ':'
                    addStyle(
                        style = SpanStyle(color = if (isKey) colors.primaryAccent else colors.success),
                        start = start,
                        end = end
                    )
                }
                ch == '-' || ch in '0'..'9' -> {
                    val start = i
                    i++
                    while (i < n && (source[i] in '0'..'9' || source[i] in setOf('.', 'e', 'E', '+', '-'))) {
                        i++
                    }
                    addStyle(SpanStyle(color = colors.secondaryAccent), start, i)
                }
                ch == 't' && source.startsWith("true", i) && isJsonLiteralBoundary(source, i, 4) -> {
                    addStyle(SpanStyle(color = colors.warning), i, i + 4)
                    i += 4
                }
                ch == 'f' && source.startsWith("false", i) && isJsonLiteralBoundary(source, i, 5) -> {
                    addStyle(SpanStyle(color = colors.warning), i, i + 5)
                    i += 5
                }
                ch == 'n' && source.startsWith("null", i) && isJsonLiteralBoundary(source, i, 4) -> {
                    addStyle(SpanStyle(color = colors.warning), i, i + 4)
                    i += 4
                }
                ch in charArrayOf('{', '}', '[', ']', ':', ',') -> {
                    addStyle(SpanStyle(color = colors.textMuted), i, i + 1)
                    i++
                }
                else -> i++
            }
        }
    }
}

private fun isJsonLiteralBoundary(source: String, start: Int, len: Int): Boolean {
    val beforeOk = start == 0 || (!source[start - 1].isLetterOrDigit() && source[start - 1] != '_')
    val end = start + len
    val afterOk = end >= source.length || (!source[end].isLetterOrDigit() && source[end] != '_')
    return beforeOk && afterOk
}

private data class UnitSlotOption(
    val optionKeyValue: String,
    val shortCode: String,
    val displayLabel: String
)

private fun unitSlotsForCategory(category: String): List<UnitSlotOption> = when {
    category.startsWith("Length") -> listOf(
        UnitSlotOption("Base (m/kg/kmh/MB)", "m", "Meters (m)"),
        UnitSlotOption("Secondary (km/lb/mph/GB)", "km", "Kilometers (km)"),
        UnitSlotOption("Tertiary (mi/g/mps/KB)", "mi", "Miles (mi)"),
        UnitSlotOption("Quaternary (ft/oz/kt/B)", "ft", "Feet (ft)")
    )
    category.startsWith("Weight") -> listOf(
        UnitSlotOption("Base (m/kg/kmh/MB)", "kg", "Kilograms (kg)"),
        UnitSlotOption("Secondary (km/lb/mph/GB)", "lb", "Pounds (lb)"),
        UnitSlotOption("Tertiary (mi/g/mps/KB)", "g", "Grams (g)"),
        UnitSlotOption("Quaternary (ft/oz/kt/B)", "oz", "Ounces (oz)")
    )
    category.startsWith("Speed") -> listOf(
        UnitSlotOption("Base (m/kg/kmh/MB)", "km/h", "km/h"),
        UnitSlotOption("Secondary (km/lb/mph/GB)", "mph", "mph"),
        UnitSlotOption("Tertiary (mi/g/mps/KB)", "m/s", "m/s"),
        UnitSlotOption("Quaternary (ft/oz/kt/B)", "knots", "knots")
    )
    else -> listOf(
        UnitSlotOption("Base (m/kg/kmh/MB)", "MiB", "MiB"),
        UnitSlotOption("Secondary (km/lb/mph/GB)", "GiB", "GiB"),
        UnitSlotOption("Tertiary (mi/g/mps/KB)", "KiB", "KiB"),
        UnitSlotOption("Quaternary (ft/oz/kt/B)", "Bytes (B)", "Bytes (B)")
    )
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.converterToolItems(
    def: ToolDefinition,
    state: ToolScreenState,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    inputFocusRequester: FocusRequester,
    targetUnitKey: String,
    onTargetUnitKeyChange: (String) -> Unit,
    onLoadSampleClick: () -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onCopyText: (String) -> Unit
) {
    // Item 1: Clean numeric input + unit/scale selectors + animated Swap button
    item(key = "converter_input") {
        val colors = ZeltonTheme.colors
        val haptics = LocalHapticFeedback.current
        val keyboard = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current
        val motionDuration = rememberMotionDuration(260)
        var swapClicks by remember { mutableFloatStateOf(0f) }
        val swapRotation by animateFloatAsState(
            targetValue = swapClicks * 180f,
            animationSpec = tween(durationMillis = motionDuration),
            label = "swap_rotation"
        )

        ZeltonCard(
            modifier = Modifier
                .widthIn(max = ZeltonSpacing.toolWidthMax)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Value",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (textFieldValue.text.isNotEmpty()) {
                        ZeltonTextButton(
                            text = "Clear",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTextFieldValueChange(TextFieldValue(""))
                            },
                            leadingIcon = Icons.Rounded.Clear
                        )
                    }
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
                    .focusRequester(inputFocusRequester),
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = ZeltonMonoStyle.fontFamily,
                    color = colors.textPrimary
                ),
                placeholder = {
                    Text(
                        text = "Enter numeric value…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textMuted
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        keyboard?.hide()
                        onRunNow()
                    }
                ),
                shape = ZeltonTheme.shapes.input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryAccent,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primaryAccent
                )
            )

            Spacer(Modifier.height(ZeltonSpacing.md))

            when (def.id) {
                "util_unit" -> {
                    val categoryOpt = def.options.filterIsInstance<ToolOption.SelectOption>().firstOrNull { it.key == "category" }
                    val selectedCategory = state.options["category"] ?: categoryOpt?.defaultValue.orEmpty()
                    val slots = unitSlotsForCategory(selectedCategory)
                    val selectedFromKey = state.options["fromUnit"] ?: "Base (m/kg/kmh/MB)"

                    if (categoryOpt != null) {
                        Text(
                            text = "Measurement",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary
                        )
                        Spacer(Modifier.height(ZeltonSpacing.sm))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                        ) {
                            categoryOpt.choices.forEach { catChoice ->
                                val shortLabel = catChoice.substringBefore(" (")
                                ZeltonCategoryChip(
                                    label = shortLabel,
                                    selected = selectedCategory == catChoice,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOptionChanged("category", catChoice)
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(ZeltonSpacing.md))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "From Unit",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary
                        )
                        AnimatedSwapChip(
                            rotationDegrees = swapRotation,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                swapClicks += 1f
                                val prevFrom = selectedFromKey
                                val nextFrom = targetUnitKey
                                onTargetUnitKeyChange(prevFrom)
                                onOptionChanged("fromUnit", nextFrom)
                            }
                        )
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        slots.forEach { slot ->
                            ZeltonCategoryChip(
                                label = slot.shortCode,
                                selected = selectedFromKey == slot.optionKeyValue,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOptionChanged("fromUnit", slot.optionKeyValue)
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(ZeltonSpacing.md))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CompareArrows,
                            contentDescription = null,
                            tint = colors.primaryAccent,
                            modifier = Modifier.size(ZeltonSpacing.iconMd)
                        )
                        Text(
                            text = "Target Unit",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        slots.forEach { slot ->
                            ZeltonCategoryChip(
                                label = slot.shortCode,
                                selected = targetUnitKey == slot.optionKeyValue,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTargetUnitKeyChange(slot.optionKeyValue)
                                }
                            )
                        }
                    }
                }

                "util_temperature" -> {
                    val scaleOpt = def.options.filterIsInstance<ToolOption.SelectOption>().firstOrNull { it.key == "scale" }
                    val selectedFrom = state.options["scale"] ?: scaleOpt?.defaultValue ?: "Celsius (°C)"
                    val scales = scaleOpt?.choices.orEmpty()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "From Scale",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary
                        )
                        AnimatedSwapChip(
                            rotationDegrees = swapRotation,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                swapClicks += 1f
                                val prev = selectedFrom
                                val next = targetUnitKey
                                onTargetUnitKeyChange(prev)
                                onOptionChanged("scale", next)
                            }
                        )
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        scales.forEach { scale ->
                            ZeltonCategoryChip(
                                label = scale,
                                selected = selectedFrom == scale,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOptionChanged("scale", scale)
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    Text(
                        text = "Target Scale",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        scales.forEach { scale ->
                            ZeltonCategoryChip(
                                label = scale,
                                selected = targetUnitKey == scale,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTargetUnitKeyChange(scale)
                                }
                            )
                        }
                    }
                }

                "util_currency" -> {
                    val fromOpt = def.options.filterIsInstance<ToolOption.SelectOption>().firstOrNull { it.key == "from" }
                    val toOpt = def.options.filterIsInstance<ToolOption.SelectOption>().firstOrNull { it.key == "to" }
                    val fromVal = state.options["from"] ?: fromOpt?.defaultValue ?: "USD"
                    val toVal = state.options["to"] ?: toOpt?.defaultValue ?: "INR"

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "From ($fromVal) → To ($toVal)",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary
                        )
                        AnimatedSwapChip(
                            rotationDegrees = swapRotation,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                swapClicks += 1f
                                onOptionChanged("from", toVal)
                                onOptionChanged("to", fromVal)
                            }
                        )
                    }
                    if (fromOpt != null) {
                        Spacer(Modifier.height(ZeltonSpacing.sm))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                        ) {
                            fromOpt.choices.forEach { code ->
                                ZeltonCategoryChip(
                                    label = code,
                                    selected = fromVal == code,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOptionChanged("from", code)
                                    }
                                )
                            }
                        }
                    }
                    if (toOpt != null) {
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        Text(
                            text = "To Currency",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary
                        )
                        Spacer(Modifier.height(ZeltonSpacing.sm))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                        ) {
                            toOpt.choices.forEach { code ->
                                ZeltonCategoryChip(
                                    label = code,
                                    selected = toVal == code,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOptionChanged("to", code)
                                    }
                                )
                            }
                        }
                    }
                    val customRate = state.options["customRate"].orEmpty()
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    OutlinedTextField(
                        value = customRate,
                        onValueChange = { onOptionChanged("customRate", it) },
                        label = { Text("Manual Rate (blank = reference/live)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = ZeltonTheme.shapes.input
                    )
                    val sendLive = state.options["sendLive"]?.toBooleanStrictOrNull() ?: false
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Switch) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOptionChanged("sendLive", (!sendLive).toString())
                            }
                            .padding(vertical = ZeltonSpacing.xs),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Fetch live FX rate (uses network)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = sendLive,
                            onCheckedChange = null,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onPrimaryAccent,
                                checkedTrackColor = colors.primaryAccent
                            )
                        )
                    }
                }
            }

            if (!def.supportsLivePreview || def.id == "util_currency") {
                Spacer(Modifier.height(ZeltonSpacing.md))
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
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    when (val res = state.result) {
        is ToolExecutionResult.Error -> {
            item(key = "converter_error") {
                ZeltonErrorBanner(
                    message = res.message,
                    line = res.line,
                    column = res.column,
                    modifier = Modifier
                        .widthIn(max = ZeltonSpacing.toolWidthMax)
                        .fillMaxWidth()
                )
            }
        }
        is ToolExecutionResult.TextOutput -> {
            item(key = "converter_output") {
                val colors = ZeltonTheme.colors
                val haptics = LocalHapticFeedback.current
                val lines = remember(res.text) {
                    res.text.lines().filter { it.isNotBlank() }
                }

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
                        Text(
                            text = "Live Conversion",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        IconButton(onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCopyText(res.text)
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy all conversions",
                                tint = colors.primaryAccent
                            )
                        }
                    }
                    val targetDisplayLabel = remember(def.id, state.options, targetUnitKey) {
                        when (def.id) {
                            "util_unit" -> {
                                val category = state.options["category"] ?: "Length (m/km/mi/ft)"
                                unitSlotsForCategory(category)
                                    .firstOrNull { it.optionKeyValue == targetUnitKey }
                                    ?.displayLabel
                            }
                            "util_temperature" -> targetUnitKey.substringBefore(" (")
                            else -> null
                        }
                    }

                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        lines.forEach { line ->
                            val splitIdx = line.indexOf(':')
                            val label = if (splitIdx > 0) line.substring(0, splitIdx).trim() else ""
                            val value = if (splitIdx > 0) line.substring(splitIdx + 1).trim() else line
                            val isTargetMatch = targetDisplayLabel != null &&
                                label.equals(targetDisplayLabel, ignoreCase = true)
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCopyText(value)
                                },
                                shape = ZeltonTheme.shapes.input,
                                color = if (isTargetMatch) colors.surfaceElevated else colors.backgroundSecondary,
                                border = BorderStroke(
                                    ZeltonSpacing.borderWidth,
                                    if (isTargetMatch) colors.primaryAccent else colors.border
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.md),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (label.isNotEmpty()) {
                                        Text(
                                            text = if (isTargetMatch) "$label · Target" else label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isTargetMatch) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isTargetMatch) colors.primaryAccent else colors.textSecondary
                                        )
                                    }
                                    Text(
                                        text = value,
                                        style = ZeltonMonoStyle.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.primaryAccent
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        else -> Unit
    }
}

@Composable
private fun AnimatedSwapChip(
    rotationDegrees: Float,
    onClick: () -> Unit
) {
    val colors = ZeltonTheme.colors
    Surface(
        onClick = onClick,
        shape = ZeltonTheme.shapes.input,
        color = colors.surfaceElevated,
        contentColor = colors.primaryAccent,
        border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
        ) {
            Icon(
                imageVector = Icons.Rounded.SwapHoriz,
                contentDescription = "Swap",
                tint = colors.primaryAccent,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = rotationDegrees }
            )
            Text(
                text = "Swap",
                style = MaterialTheme.typography.labelLarge,
                color = colors.primaryAccent
            )
        }
    }
}
