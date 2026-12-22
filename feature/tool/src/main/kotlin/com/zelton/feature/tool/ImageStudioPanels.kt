package com.zelton.feature.tool

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.zelton.core.io.SafFileHelper
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonCategoryChip
import com.zelton.designsystem.components.ZeltonErrorBanner
import com.zelton.designsystem.components.ZeltonLoadingState
import com.zelton.designsystem.components.ZeltonPrimaryButton
import com.zelton.designsystem.components.ZeltonSlider
import com.zelton.designsystem.components.ZeltonTextButton
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.designsystem.typography.ZeltonMonoStyle
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionResult
import java.io.File
import kotlin.math.roundToInt

@Composable
private fun StudioImagePickerCard(
    title: String,
    selectedFiles: List<com.zelton.core.io.UriFileMetadata>,
    isMulti: Boolean,
    hint: String,
    onPickImage: () -> Unit,
    onRemoveFile: (Int) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val first = selectedFiles.firstOrNull()
    val dims = rememberImageDimensions(first?.uriString)

    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            if (selectedFiles.isNotEmpty()) {
                ZeltonTextButton(
                    text = if (isMulti) "Add More" else "Change",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPickImage()
                    }
                )
            }
        }
        Spacer(Modifier.height(ZeltonSpacing.sm))
        if (first == null) {
            Surface(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPickImage()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = ZeltonTheme.shapes.input,
                color = colors.surfaceElevated,
                border = BorderStroke(ZeltonSpacing.borderWidth, colors.primaryAccent.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = ZeltonSpacing.xl, horizontal = ZeltonSpacing.lg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(34.dp))
                    Text(hint, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, textAlign = TextAlign.Center)
                    ZeltonPrimaryButton(
                        text = if (isMulti) "Select Images" else "Choose Image",
                        onClick = onPickImage,
                        leadingIcon = Icons.Rounded.AddPhotoAlternate
                    )
                }
            }
        } else {
            val infoParts = buildList {
                add(first.displayName)
                dims?.let { add("${it.width}×${it.height}") }
                if (first.sizeBytes >= 0) add(SafFileHelper.formatBytes(first.sizeBytes))
            }.joinToString(" · ")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = infoParts,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selectedFiles.size > 1) {
                    Text(
                        text = "${selectedFiles.size} selected",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primaryAccent
                    )
                }
                IconButton(onClick = { onRemoveFile(0) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun StudioImageOutputCard(
    result: ToolExecutionResult?,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit
) {
    val colors = ZeltonTheme.colors
    when (result) {
        is ToolExecutionResult.Error -> ZeltonErrorBanner(message = result.message, line = result.line, column = result.column)
        is ToolExecutionResult.FileOutput -> {
            if (result.stats.isNotEmpty()) StatSummaryStrip(stats = result.stats)
            ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                Text(
                    text = result.message.ifBlank { "Image Ready" },
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(ZeltonSpacing.md))
                Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
                    result.files.forEach { file ->
                        AsyncImage(
                            model = File(file.filePath),
                            contentDescription = file.displayName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(ZeltonTheme.shapes.input)
                                .background(colors.backgroundSecondary)
                                .clickable { onViewFile(file) }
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
        else -> Unit
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ImageMemeCaptionStudioPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    onPickImage: () -> Unit,
    onRemoveFile: (Int) -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    val selected = state.selectedFiles.firstOrNull()
    val previewBmp = rememberImageDimensions(selected?.uriString)
    val styleMode = state.options["styleMode"] ?: "White Caption Box"
    val boxPosition = state.options["boxPosition"] ?: "Top"
    val boxTheme = state.options["boxTheme"] ?: "White"
    val boxFontSize = state.options["boxFontSize"] ?: "Medium"
    val boxAlign = state.options["boxAlign"] ?: "Center"
    val topText = state.options["topText"] ?: "WHEN THE BUILD PASSES"
    val bottomText = state.options["bottomText"] ?: "FIRST TRY"

    val isBoxMode = styleMode.contains("Box", ignoreCase = true)
    val isDarkBox = boxTheme.contains("Dark", ignoreCase = true)
    val boxBg = if (isDarkBox) Color(0xFF111827) else Color.White
    val boxFg = if (isDarkBox) Color.White else Color(0xFF111827)
    val fontSizeSp = when (boxFontSize) {
        "Small" -> 14.sp
        "Large" -> 21.sp
        else -> 17.sp
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        StudioImagePickerCard(
            title = "Source Photo",
            selectedFiles = state.selectedFiles,
            isMulti = false,
            hint = "Pick a photo to frame with a White Caption Box or Classic Meme impact captions",
            onPickImage = onPickImage,
            onRemoveFile = onRemoveFile
        )

        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("Caption Style", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                listOf("White Caption Box", "Classic Meme").forEach { mode ->
                    ZeltonCategoryChip(
                        label = mode,
                        selected = styleMode == mode,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOptionChanged("styleMode", mode)
                        }
                    )
                }
            }

            Spacer(Modifier.height(ZeltonSpacing.md))

            OutlinedTextField(
                value = topText,
                onValueChange = { onOptionChanged("topText", it) },
                label = { Text(if (isBoxMode) "Caption Text" else "Top Text") },
                modifier = Modifier.fillMaxWidth(),
                minLines = if (isBoxMode) 2 else 1,
                maxLines = 4,
                shape = ZeltonTheme.shapes.input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryAccent,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primaryAccent
                )
            )

            if (!isBoxMode) {
                Spacer(Modifier.height(ZeltonSpacing.sm))
                OutlinedTextField(
                    value = bottomText,
                    onValueChange = { onOptionChanged("bottomText", it) },
                    label = { Text("Bottom Text") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = ZeltonTheme.shapes.input,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primaryAccent,
                        unfocusedBorderColor = colors.border,
                        cursorColor = colors.primaryAccent
                    )
                )
            } else {
                Spacer(Modifier.height(ZeltonSpacing.md))
                Text("Box Position & Theme", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                Spacer(Modifier.height(ZeltonSpacing.xs))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    listOf("Top", "Bottom").forEach { pos ->
                        ZeltonCategoryChip(
                            label = pos,
                            selected = boxPosition == pos,
                            onClick = { onOptionChanged("boxPosition", pos) }
                        )
                    }
                    val isDarkSelected = boxTheme.contains("Dark", ignoreCase = true)
                    ZeltonCategoryChip(
                        label = "White Box",
                        selected = !isDarkSelected,
                        onClick = { onOptionChanged("boxTheme", "White") }
                    )
                    ZeltonCategoryChip(
                        label = "Dark Box",
                        selected = isDarkSelected,
                        onClick = { onOptionChanged("boxTheme", "Dark") }
                    )
                }
                Spacer(Modifier.height(ZeltonSpacing.sm))
                Text("Text Size & Alignment", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                Spacer(Modifier.height(ZeltonSpacing.xs))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    listOf("Small", "Medium", "Large").forEach { sz ->
                        ZeltonCategoryChip(
                            label = sz,
                            selected = boxFontSize == sz,
                            onClick = { onOptionChanged("boxFontSize", sz) }
                        )
                    }
                    listOf("Center", "Left").forEach { al ->
                        ZeltonCategoryChip(
                            label = al,
                            selected = boxAlign == al,
                            onClick = { onOptionChanged("boxAlign", al) }
                        )
                    }
                }
            }

            if (selected != null) {
                Spacer(Modifier.height(ZeltonSpacing.md))
                Text("Live WYSIWYG Preview", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(Modifier.height(ZeltonSpacing.xs))
                if (isBoxMode) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(ZeltonTheme.shapes.input)
                            .border(BorderStroke(ZeltonSpacing.borderWidth, colors.border), ZeltonTheme.shapes.input)
                    ) {
                        val captionBar: @Composable () -> Unit = {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(boxBg)
                                    .padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.md)
                            ) {
                                Text(
                                    text = topText.ifBlank { "Your caption appears here" },
                                    color = boxFg,
                                    fontSize = fontSizeSp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = if (boxAlign == "Left") TextAlign.Start else TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        if (boxPosition != "Bottom") captionBar()
                        AsyncImage(
                            model = Uri.parse(selected.uriString),
                            contentDescription = selected.displayName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .background(Color.Black)
                        )
                        if (boxPosition == "Bottom") captionBar()
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .clip(ZeltonTheme.shapes.input)
                            .background(Color.Black)
                    ) {
                        AsyncImage(
                            model = Uri.parse(selected.uriString),
                            contentDescription = selected.displayName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        val memeTextStyle = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            shadow = Shadow(color = Color.Black, offset = Offset(2f, 2f), blurRadius = 4f)
                        )
                        if (topText.isNotBlank()) {
                            Text(
                                text = topText.uppercase(),
                                style = memeTextStyle,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(ZeltonSpacing.sm)
                            )
                        }
                        if (bottomText.isNotBlank()) {
                            Text(
                                text = bottomText.uppercase(),
                                style = memeTextStyle,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(ZeltonSpacing.sm)
                            )
                        }
                    }
                }
                if (previewBmp != null) {
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    Text(
                        text = "Original photo: ${previewBmp.width}×${previewBmp.height} px (uncropped)",
                        style = ZeltonMonoStyle,
                        color = colors.textMuted
                    )
                }
            }
        }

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
            leadingIcon = Icons.Rounded.FormatQuote,
            modifier = Modifier.fillMaxWidth()
        )

        if (state.isRunning) {
            ZeltonLoadingState(
                title = "Rendering captioned image…",
                subtitle = state.progressMessage.ifBlank { "Encoding PNG locally" },
                progress = state.progress
            )
        }

        StudioImageOutputCard(state.result, onSaveFile, onShareFile, onViewFile)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ImageCropStudioPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    onPickImage: () -> Unit,
    onRemoveFile: (Int) -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val selected = state.selectedFiles.firstOrNull()
    val dims = rememberImageDimensions(selected?.uriString)
    val ratio = state.options["ratio"] ?: "1:1 Square"
    val insetPct = (state.options["insetPct"]?.toFloatOrNull() ?: 10f).coerceIn(0f, 40f)

    val cropDims = remember(dims, ratio, insetPct) {
        if (dims == null) null
        else {
            val w = dims.width
            val h = dims.height
            fun fit(target: Double): Pair<Int, Int> {
                val cur = w.toDouble() / h.coerceAtLeast(1)
                return if (cur > target) (h * target).roundToInt().coerceIn(1, w) to h
                else w to (w / target).roundToInt().coerceIn(1, h)
            }
            when (ratio) {
                "1:1 Square" -> minOf(w, h).let { it to it }
                "4:3" -> fit(4.0 / 3.0)
                "16:9" -> fit(16.0 / 9.0)
                else -> {
                    val factor = (100.0 - 2.0 * insetPct) / 100.0
                    (w * factor).roundToInt().coerceAtLeast(1) to (h * factor).roundToInt().coerceAtLeast(1)
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        StudioImagePickerCard(
            title = "Source Image",
            selectedFiles = state.selectedFiles,
            isMulti = false,
            hint = "Pick an image to preview crop bounds & exact output pixel size",
            onPickImage = onPickImage,
            onRemoveFile = onRemoveFile
        )

        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("Aspect Preset", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                listOf("1:1 Square", "4:3", "16:9", "Center Inset").forEach { choice ->
                    ZeltonCategoryChip(
                        label = choice,
                        selected = ratio == choice,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOptionChanged("ratio", choice)
                        }
                    )
                }
            }
            if (ratio == "Center Inset") {
                Spacer(Modifier.height(ZeltonSpacing.md))
                ZeltonSlider(
                    label = "Center Inset",
                    value = insetPct,
                    onValueChange = { onOptionChanged("insetPct", it.roundToInt().toString()) },
                    valueRange = 0f..40f,
                    step = 2f,
                    unit = "%"
                )
            }

            if (selected != null) {
                Spacer(Modifier.height(ZeltonSpacing.md))
                val previewRatio = if (dims != null && dims.height > 0) {
                    (dims.width.toFloat() / dims.height).coerceIn(0.6f, 2.2f)
                } else 1.33f
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(previewRatio)
                        .clip(ZeltonTheme.shapes.input)
                        .background(colors.backgroundSecondary)
                ) {
                    AsyncImage(
                        model = Uri.parse(selected.uriString),
                        contentDescription = selected.displayName,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )
                    val accent = colors.primaryAccent
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val (cw, ch) = if (dims != null && cropDims != null && dims.width > 0 && dims.height > 0) {
                            (cropDims.first.toFloat() / dims.width) * size.width to
                                (cropDims.second.toFloat() / dims.height) * size.height
                        } else {
                            size.width * 0.8f to size.height * 0.8f
                        }
                        val left = (size.width - cw) / 2f
                        val top = (size.height - ch) / 2f
                        drawRect(color = Color.Black.copy(alpha = 0.45f))
                        drawRect(
                            color = Color.Transparent,
                            topLeft = Offset(left, top),
                            size = Size(cw, ch)
                        )
                        drawRect(
                            color = accent,
                            topLeft = Offset(left, top),
                            size = Size(cw, ch),
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }
                if (cropDims != null && dims != null) {
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Text(
                        text = "Crop output: ${cropDims.first}×${cropDims.second} px (from ${dims.width}×${dims.height} px)",
                        style = ZeltonMonoStyle,
                        color = colors.primaryAccent
                    )
                }
            }
        }

        ZeltonPrimaryButton(
            text = def.actionLabel,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onRunNow()
            },
            enabled = !state.isRunning,
            isLoading = state.isRunning,
            leadingIcon = Icons.Rounded.Crop,
            modifier = Modifier.fillMaxWidth()
        )

        if (state.isRunning) {
            ZeltonLoadingState(title = "Cropping image…", progress = state.progress)
        }

        StudioImageOutputCard(state.result, onSaveFile, onShareFile, onViewFile)
    }
}

@Composable
internal fun ImageFiltersStudioPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    onPickImage: () -> Unit,
    onRemoveFile: (Int) -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val selected = state.selectedFiles.firstOrNull()
    val brightness = (state.options["brightness"]?.toFloatOrNull() ?: 0f).coerceIn(-100f, 100f)
    val contrast = (state.options["contrast"]?.toFloatOrNull() ?: 1f).coerceIn(0.5f, 2.0f)
    val saturation = (state.options["saturation"]?.toFloatOrNull() ?: 1.2f).coerceIn(0f, 2.0f)

    val liveFilter = remember(brightness, contrast, saturation) {
        val satMatrix = ColorMatrix().apply { setToSaturation(saturation) }
        val translate = (1f - contrast) * 128f + brightness
        val bcMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        bcMatrix.timesAssign(satMatrix)
        ColorFilter.colorMatrix(bcMatrix)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        StudioImagePickerCard(
            title = "Source Image",
            selectedFiles = state.selectedFiles,
            isMulti = false,
            hint = "Pick an image to adjust brightness, contrast & saturation with live color filter preview",
            onPickImage = onPickImage,
            onRemoveFile = onRemoveFile
        )

        if (selected != null) {
            ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                Text("Live Filter Preview", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                Spacer(Modifier.height(ZeltonSpacing.sm))
                AsyncImage(
                    model = Uri.parse(selected.uriString),
                    contentDescription = selected.displayName,
                    contentScale = ContentScale.Fit,
                    colorFilter = liveFilter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(ZeltonTheme.shapes.input)
                        .background(colors.backgroundSecondary)
                )
            }
        }

        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("Color Adjustments", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.md))
            ZeltonSlider(
                label = "Brightness",
                value = brightness,
                onValueChange = { onOptionChanged("brightness", it.roundToInt().toString()) },
                valueRange = -100f..100f,
                step = 5f
            )
            Spacer(Modifier.height(ZeltonSpacing.sm))
            ZeltonSlider(
                label = "Contrast",
                value = contrast,
                onValueChange = { onOptionChanged("contrast", it.toString()) },
                valueRange = 0.5f..2.0f,
                step = 0.1f
            )
            Spacer(Modifier.height(ZeltonSpacing.sm))
            ZeltonSlider(
                label = "Saturation",
                value = saturation,
                onValueChange = { onOptionChanged("saturation", it.toString()) },
                valueRange = 0f..2.0f,
                step = 0.1f
            )
        }

        ZeltonPrimaryButton(
            text = def.actionLabel,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onRunNow()
            },
            enabled = !state.isRunning,
            isLoading = state.isRunning,
            leadingIcon = Icons.Rounded.AutoFixHigh,
            modifier = Modifier.fillMaxWidth()
        )

        if (state.isRunning) {
            ZeltonLoadingState(title = "Applying color filters…", progress = state.progress)
        }

        StudioImageOutputCard(state.result, onSaveFile, onShareFile, onViewFile)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ImageWatermarkStudioPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    onPickImages: () -> Unit,
    onRemoveFile: (Int) -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val selected = state.selectedFiles.firstOrNull()
    val watermarkText = state.options["text"] ?: "© Zelton"
    val position = state.options["position"] ?: "Bottom Right"
    val opacity = (state.options["opacity"]?.toFloatOrNull() ?: 55f).coerceIn(15f, 100f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        StudioImagePickerCard(
            title = "Target Image(s)",
            selectedFiles = state.selectedFiles,
            isMulti = true,
            hint = "Pick one or more images to stamp with a custom translucent watermark",
            onPickImage = onPickImages,
            onRemoveFile = onRemoveFile
        )

        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("Watermark Controls", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.md))
            OutlinedTextField(
                value = watermarkText,
                onValueChange = { onOptionChanged("text", it) },
                label = { Text("Watermark Text") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = ZeltonTheme.shapes.input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryAccent,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primaryAccent
                )
            )
            Spacer(Modifier.height(ZeltonSpacing.md))
            Text("Placement", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                listOf("Bottom Right", "Center", "Bottom Left").forEach { pos ->
                    ZeltonCategoryChip(
                        label = pos,
                        selected = position == pos,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOptionChanged("position", pos)
                        }
                    )
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.md))
            ZeltonSlider(
                label = "Opacity",
                value = opacity,
                onValueChange = { onOptionChanged("opacity", it.roundToInt().toString()) },
                valueRange = 15f..100f,
                step = 5f,
                unit = "%"
            )

            if (selected != null && watermarkText.isNotBlank()) {
                Spacer(Modifier.height(ZeltonSpacing.md))
                Text("Placement Preview", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(Modifier.height(ZeltonSpacing.xs))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(ZeltonTheme.shapes.input)
                        .background(colors.backgroundSecondary)
                ) {
                    AsyncImage(
                        model = Uri.parse(selected.uriString),
                        contentDescription = selected.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    val align = when (position) {
                        "Center" -> Alignment.Center
                        "Bottom Left" -> Alignment.BottomStart
                        else -> Alignment.BottomEnd
                    }
                    Text(
                        text = watermarkText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = (opacity / 100f).coerceIn(0.15f, 1f)),
                            shadow = Shadow(color = Color.Black.copy(alpha = opacity / 100f), offset = Offset(2f, 2f), blurRadius = 3f)
                        ),
                        modifier = Modifier
                            .align(align)
                            .padding(ZeltonSpacing.md)
                    )
                }
            }
        }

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
            leadingIcon = Icons.Rounded.BrandingWatermark,
            modifier = Modifier.fillMaxWidth()
        )

        if (state.isRunning) {
            ZeltonLoadingState(title = "Stamping watermark…", progress = state.progress)
        }

        StudioImageOutputCard(state.result, onSaveFile, onShareFile, onViewFile)
    }
}
