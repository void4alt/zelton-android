package com.zelton.feature.tool

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.exifinterface.media.ExifInterface
import coil.compose.AsyncImage
import com.zelton.core.io.SafFileHelper
import com.zelton.core.io.UriFileMetadata
import com.zelton.designsystem.color.DeepEspresso
import com.zelton.designsystem.color.HoneyYellow
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonCategoryChip
import com.zelton.designsystem.components.ZeltonErrorBanner
import com.zelton.designsystem.components.ZeltonLoadingState
import com.zelton.designsystem.components.ZeltonOutlinedButton
import com.zelton.designsystem.components.ZeltonPrimaryButton
import com.zelton.designsystem.components.ZeltonSlider
import com.zelton.designsystem.components.ZeltonTextButton
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.designsystem.typography.ZeltonMonoStyle
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ToolInputType
import com.zelton.domain.model.ToolOutputType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// ============================================================================
// SHARED WORKBENCH PRIMITIVES
// ============================================================================

@Composable
private fun workbenchFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ZeltonTheme.colors.primaryAccent,
    unfocusedBorderColor = ZeltonTheme.colors.border,
    cursorColor = ZeltonTheme.colors.primaryAccent,
    focusedLabelColor = ZeltonTheme.colors.primaryAccent
)

@Composable
private fun WorkbenchTextInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 5,
    keyboardType: KeyboardType = KeyboardType.Text,
    mono: Boolean = false
) {
    val colors = ZeltonTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (placeholder.isNotEmpty()) {
            { Text(placeholder, color = colors.textMuted) }
        } else null,
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        textStyle = (if (mono) ZeltonMonoStyle else MaterialTheme.typography.bodyMedium).copy(color = colors.textPrimary),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = ZeltonTheme.shapes.input,
        colors = workbenchFieldColors()
    )
}

@Composable
private fun WorkbenchSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle(!checked)
            }
            .padding(vertical = ZeltonSpacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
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

@Composable
private fun WorkbenchFileQueueCard(
    title: String,
    files: List<UriFileMetadata>,
    isMulti: Boolean,
    emptyHint: String,
    pickLabel: String,
    mimeFilters: Array<String>,
    showImageThumbs: Boolean,
    onPickSingleFile: (Array<String>) -> Unit,
    onPickMultiFiles: (Array<String>) -> Unit,
    onRemoveFile: (String) -> Unit,
    onMoveFile: ((Int, Int) -> Unit)? = null,
    trailingBadge: String? = null
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val launchPick = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (isMulti) onPickMultiFiles(mimeFilters) else onPickSingleFile(mimeFilters)
    }

    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = if (isMulti && files.isNotEmpty()) "$title (${files.size})" else title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!trailingBadge.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = trailingBadge,
                            style = ZeltonMonoStyle.copy(fontSize = 11.sp),
                            color = colors.primaryAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            if (files.isNotEmpty()) {
                ZeltonTextButton(
                    text = if (isMulti) "Add More" else "Change",
                    onClick = launchPick,
                    leadingIcon = Icons.Rounded.FileOpen
                )
            }
        }

        Spacer(Modifier.height(ZeltonSpacing.sm))

        if (files.isEmpty()) {
            Surface(
                onClick = launchPick,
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
                    Icon(
                        imageVector = if (showImageThumbs) Icons.Rounded.AddPhotoAlternate else Icons.Rounded.FileOpen,
                        contentDescription = null,
                        tint = colors.primaryAccent,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = emptyHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    ZeltonPrimaryButton(
                        text = pickLabel,
                        onClick = launchPick,
                        leadingIcon = if (showImageThumbs) Icons.Rounded.AddPhotoAlternate else Icons.Rounded.FileOpen
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                files.forEachIndexed { idx, file ->
                    val dims = if (showImageThumbs) rememberImageDimensions(file.uriString) else null
                    val sizeText = if (file.sizeBytes >= 0L) SafFileHelper.formatBytes(file.sizeBytes) else "Unknown size"
                    val metaText = buildList {
                        dims?.let { add("${it.width}×${it.height}") }
                        if (!showImageThumbs) add(file.mimeType.substringAfter('/').uppercase(Locale.ROOT))
                        add(sizeText)
                    }.joinToString(" · ")

                    Surface(
                        shape = ZeltonTheme.shapes.input,
                        color = colors.surfaceElevated,
                        border = BorderStroke(ZeltonSpacing.borderWidth, colors.borderSubtle)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = ZeltonSpacing.sm, vertical = ZeltonSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (showImageThumbs) {
                                AsyncImage(
                                    model = Uri.parse(file.uriString),
                                    contentDescription = file.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(ZeltonTheme.shapes.small)
                                        .background(colors.backgroundSecondary)
                                )
                                Spacer(Modifier.width(ZeltonSpacing.sm))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isMulti && files.size > 1) "${idx + 1}. ${file.displayName}" else file.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = metaText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isMulti && files.size > 1 && onMoveFile != null) {
                                IconButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMoveFile(idx, idx - 1)
                                    },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMoveFile(idx, idx + 1)
                                    },
                                    enabled = idx < files.lastIndex,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                                }
                            }
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onRemoveFile(file.uriString)
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkbenchBatchExportBar(
    files: List<GeneratedFile>,
    defId: String,
    onSaveAllToNewFolder: (List<GeneratedFile>, String) -> Unit,
    onDownloadAllAsZip: (List<GeneratedFile>, String) -> Unit
) {
    if (files.size <= 1) return
    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
        ZeltonPrimaryButton(
            text = "Save All to New Folder (${files.size})",
            onClick = { onSaveAllToNewFolder(files, "zelton_$defId") },
            leadingIcon = Icons.Rounded.CreateNewFolder,
            modifier = Modifier.fillMaxWidth()
        )
        ZeltonOutlinedButton(
            text = "Download All as ZIP (${files.size})",
            onClick = { onDownloadAllAsZip(files, "zelton_${defId}_bundle.zip") },
            leadingIcon = Icons.Rounded.FolderZip,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun WorkbenchTextResultCard(
    title: String,
    result: ToolExecutionResult.TextOutput,
    onCopyText: (String) -> Unit,
    onExportText: (ToolExecutionResult.TextOutput) -> Unit,
    onShareText: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    if (result.stats.isNotEmpty()) {
        StatSummaryStrip(stats = result.stats)
    }
    ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Row {
                IconButton(onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCopyText(result.text)
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent)
                }
                IconButton(onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onExportText(result)
                }) {
                    Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary)
                }
                IconButton(onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onShareText(result)
                }) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textSecondary)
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
                text = result.text,
                style = ZeltonMonoStyle.copy(color = colors.textPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(ZeltonSpacing.md)
            )
        }
    }
}

@Composable
private fun WorkbenchStandardFileResult(
    def: ToolDefinition,
    result: ToolExecutionResult.FileOutput,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit,
    onSaveAllToNewFolder: (List<GeneratedFile>, String) -> Unit,
    onDownloadAllAsZip: (List<GeneratedFile>, String) -> Unit,
    gridImages: Boolean = false
) {
    val colors = ZeltonTheme.colors
    if (result.stats.isNotEmpty()) {
        StatSummaryStrip(stats = result.stats)
    }
    ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
        Text(
            text = result.message.ifBlank { "Output Ready" },
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary
        )
        if (result.files.size > 1) {
            Spacer(Modifier.height(ZeltonSpacing.md))
            WorkbenchBatchExportBar(
                files = result.files,
                defId = def.id,
                onSaveAllToNewFolder = onSaveAllToNewFolder,
                onDownloadAllAsZip = onDownloadAllAsZip
            )
        }
        Spacer(Modifier.height(ZeltonSpacing.md))
        if (gridImages && result.files.size > 1 && result.files.all { it.mimeType.startsWith("image/") }) {
            val rows = result.files.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        pair.forEach { file ->
                            Surface(
                                shape = ZeltonTheme.shapes.input,
                                color = colors.surfaceElevated,
                                border = BorderStroke(ZeltonSpacing.borderWidth, colors.borderSubtle),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(ZeltonSpacing.sm),
                                    verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
                                ) {
                                    AsyncImage(
                                        model = File(file.filePath),
                                        contentDescription = file.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(124.dp)
                                            .clip(ZeltonTheme.shapes.small)
                                            .background(colors.backgroundSecondary)
                                            .clickable { onViewFile(file) }
                                    )
                                    Text(
                                        text = file.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = SafFileHelper.formatBytes(file.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        IconButton(onClick = { onViewFile(file) }, modifier = Modifier.size(34.dp)) {
                                            Icon(Icons.Rounded.Visibility, contentDescription = "View", tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onSaveFile(file) }, modifier = Modifier.size(34.dp)) {
                                            Icon(Icons.Rounded.Download, contentDescription = "Save", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onShareFile(file) }, modifier = Modifier.size(34.dp)) {
                                            Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
                result.files.forEach { file ->
                    when {
                        file.mimeType.startsWith("image/") -> {
                            AsyncImage(
                                model = File(file.filePath),
                                contentDescription = file.displayName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .clip(ZeltonTheme.shapes.input)
                                    .background(colors.backgroundSecondary)
                                    .clickable { onViewFile(file) }
                            )
                        }
                        file.mimeType.startsWith("audio/") -> AudioOutputPreviewCard(file = file)
                        file.mimeType.startsWith("video/") -> VideoOutputPreviewCard(file = file)
                        file.mimeType == "application/pdf" -> PdfOutputPreviewCard(file = file, onClick = { onViewFile(file) })
                    }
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

// ============================================================================
// 1. IMAGE STUDIO PRO (25 tools -> specialUiKey = "image_studio_pro")
// ============================================================================

private data class LiveSwatchInfo(
    val colorInt: Int,
    val hex: String,
    val rgbLabel: String,
    val sharePct: Float,
    val contrastWhite: Float,
    val contrastBlack: Float
)

private fun openUriStream(context: Context, uriString: String) =
    runCatching {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file") File(uri.path ?: return@runCatching null).inputStream()
        else context.contentResolver.openInputStream(uri)
    }.getOrNull()

private fun decodeSampledBitmap(context: Context, uriString: String, maxDim: Int): Bitmap? =
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openUriStream(context, uriString)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        openUriStream(context, uriString)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }.getOrNull()

@Composable
private fun rememberLiveColorSwatches(uriString: String?, count: Int): List<LiveSwatchInfo> {
    val context = LocalContext.current
    return produceState<List<LiveSwatchInfo>>(initialValue = emptyList(), uriString, count) {
        if (uriString.isNullOrBlank()) {
            value = emptyList()
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            val bmp = decodeSampledBitmap(context, uriString, maxDim = 256) ?: return@withContext emptyList()
            try {
                val scaled = Bitmap.createScaledBitmap(bmp, 48, 48, true)
                val pixels = IntArray(48 * 48)
                try {
                    scaled.getPixels(pixels, 0, 48, 0, 0, 48, 48)
                } finally {
                    if (scaled !== bmp && !scaled.isRecycled) scaled.recycle()
                }
                val buckets = HashMap<Int, Int>()
                var total = 0
                for (p in pixels) {
                    if (AndroidColor.alpha(p) < 128) continue
                    val r = (AndroidColor.red(p) / 24) * 24 + 12
                    val g = (AndroidColor.green(p) / 24) * 24 + 12
                    val b = (AndroidColor.blue(p) / 24) * 24 + 12
                    val key = AndroidColor.rgb(r.coerceAtMost(255), g.coerceAtMost(255), b.coerceAtMost(255))
                    buckets[key] = (buckets[key] ?: 0) + 1
                    total++
                }
                if (total == 0) return@withContext emptyList()
                buckets.entries.sortedByDescending { it.value }.take(count.coerceIn(3, 10)).map { (c, hits) ->
                    val r = AndroidColor.red(c)
                    val g = AndroidColor.green(c)
                    val b = AndroidColor.blue(c)
                    val lum = Color(c).luminance()
                    val cWhite = (1f + 0.05f) / (lum + 0.05f)
                    val cBlack = (lum + 0.05f) / 0.05f
                    LiveSwatchInfo(
                        colorInt = c,
                        hex = String.format(Locale.US, "#%02X%02X%02X", r, g, b),
                        rgbLabel = "rgb($r, $g, $b)",
                        sharePct = hits * 100f / total,
                        contrastWhite = cWhite,
                        contrastBlack = cBlack
                    )
                }
            } finally {
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
    }.value
}

@Composable
private fun rememberExifTagPairs(uriString: String?): List<Pair<String, String>> {
    val context = LocalContext.current
    return produceState<List<Pair<String, String>>>(initialValue = emptyList(), uriString) {
        if (uriString.isNullOrBlank()) {
            value = emptyList()
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriString)
                val exif = if (uri.scheme == "file") {
                    ExifInterface(File(uri.path ?: return@runCatching emptyList()))
                } else {
                    context.contentResolver.openInputStream(uri)?.use { ExifInterface(it) }
                        ?: return@runCatching emptyList()
                }
                val tagLabels = listOf(
                    ExifInterface.TAG_MAKE to "Camera Make",
                    ExifInterface.TAG_MODEL to "Camera Model",
                    ExifInterface.TAG_DATETIME to "Date Taken",
                    ExifInterface.TAG_IMAGE_WIDTH to "Width",
                    ExifInterface.TAG_IMAGE_LENGTH to "Height",
                    ExifInterface.TAG_ORIENTATION to "Orientation",
                    ExifInterface.TAG_F_NUMBER to "Aperture (f/)",
                    ExifInterface.TAG_EXPOSURE_TIME to "Exposure Time",
                    ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY to "ISO",
                    ExifInterface.TAG_FOCAL_LENGTH to "Focal Length",
                    ExifInterface.TAG_GPS_LATITUDE to "GPS Latitude",
                    ExifInterface.TAG_GPS_LONGITUDE to "GPS Longitude"
                )
                tagLabels.mapNotNull { (tag, label) ->
                    exif.getAttribute(tag)?.takeIf { it.isNotBlank() }?.let { label to it }
                }
            }.getOrDefault(emptyList())
        }
    }.value
}

@Composable
private fun rememberLiveImageEffectBitmap(
    uriString: String?,
    toolId: String,
    blockSize: Int,
    blurRadius: Int,
    sharpenAmount: Float,
    bgMode: String,
    bgTolerance: Int
): Bitmap? {
    val context = LocalContext.current
    return produceState<Bitmap?>(
        initialValue = null,
        uriString, toolId, blockSize, blurRadius, sharpenAmount, bgMode, bgTolerance
    ) {
        if (uriString.isNullOrBlank() || toolId !in setOf("image_pixelate", "image_blur", "image_sharpen", "image_bg_remove")) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            val src = decodeSampledBitmap(context, uriString, maxDim = 320) ?: return@withContext null
            try {
                when (toolId) {
                    "image_pixelate" -> {
                        val b = (blockSize / 2).coerceIn(2, 48)
                        val sw = max(1, src.width / b)
                        val sh = max(1, src.height / b)
                        val down = Bitmap.createScaledBitmap(src, sw, sh, false)
                        try {
                            Bitmap.createScaledBitmap(down, src.width, src.height, false)
                        } finally {
                            if (down !== src && !down.isRecycled) down.recycle()
                        }
                    }
                    "image_blur" -> {
                        val r = blurRadius.coerceIn(1, 20)
                        val w = src.width
                        val h = src.height
                        val pix = IntArray(w * h)
                        src.getPixels(pix, 0, w, 0, 0, w, h)
                        val out = IntArray(w * h)
                        val div = r * 2 + 1
                        val tmp = IntArray(w * h)
                        for (y in 0 until h) {
                            var aS = 0; var rS = 0; var gS = 0; var bS = 0
                            val off = y * w
                            for (k in -r..r) {
                                val c = pix[off + k.coerceIn(0, w - 1)]
                                aS += (c ushr 24) and 0xFF; rS += (c ushr 16) and 0xFF; gS += (c ushr 8) and 0xFF; bS += c and 0xFF
                            }
                            for (x in 0 until w) {
                                tmp[off + x] = ((aS / div) shl 24) or ((rS / div) shl 16) or ((gS / div) shl 8) or (bS / div)
                                val cOut = pix[off + (x - r).coerceIn(0, w - 1)]
                                val cIn = pix[off + (x + r + 1).coerceIn(0, w - 1)]
                                aS += ((cIn ushr 24) and 0xFF) - ((cOut ushr 24) and 0xFF)
                                rS += ((cIn ushr 16) and 0xFF) - ((cOut ushr 16) and 0xFF)
                                gS += ((cIn ushr 8) and 0xFF) - ((cOut ushr 8) and 0xFF)
                                bS += (cIn and 0xFF) - (cOut and 0xFF)
                            }
                        }
                        for (x in 0 until w) {
                            var aS = 0; var rS = 0; var gS = 0; var bS = 0
                            for (k in -r..r) {
                                val c = tmp[k.coerceIn(0, h - 1) * w + x]
                                aS += (c ushr 24) and 0xFF; rS += (c ushr 16) and 0xFF; gS += (c ushr 8) and 0xFF; bS += c and 0xFF
                            }
                            for (y in 0 until h) {
                                out[y * w + x] = ((aS / div) shl 24) or ((rS / div) shl 16) or ((gS / div) shl 8) or (bS / div)
                                val cOut = tmp[(y - r).coerceIn(0, h - 1) * w + x]
                                val cIn = tmp[(y + r + 1).coerceIn(0, h - 1) * w + x]
                                aS += ((cIn ushr 24) and 0xFF) - ((cOut ushr 24) and 0xFF)
                                rS += ((cIn ushr 16) and 0xFF) - ((cOut ushr 16) and 0xFF)
                                gS += ((cIn ushr 8) and 0xFF) - ((cOut ushr 8) and 0xFF)
                                bS += (cIn and 0xFF) - (cOut and 0xFF)
                            }
                        }
                        Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
                    }
                    "image_sharpen" -> {
                        val w = src.width
                        val h = src.height
                        val pix = IntArray(w * h)
                        src.getPixels(pix, 0, w, 0, 0, w, h)
                        val out = IntArray(w * h)
                        val center = 1f + 4f * sharpenAmount
                        val edge = -sharpenAmount
                        for (y in 0 until h) {
                            for (x in 0 until w) {
                                if (x == 0 || y == 0 || x == w - 1 || y == h - 1) {
                                    out[y * w + x] = pix[y * w + x]
                                    continue
                                }
                                val c = pix[y * w + x]
                                val n = pix[(y - 1) * w + x]
                                val s = pix[(y + 1) * w + x]
                                val e = pix[y * w + x + 1]
                                val wP = pix[y * w + x - 1]
                                val r = (AndroidColor.red(c) * center + (AndroidColor.red(n) + AndroidColor.red(s) + AndroidColor.red(e) + AndroidColor.red(wP)) * edge).roundToInt().coerceIn(0, 255)
                                val g = (AndroidColor.green(c) * center + (AndroidColor.green(n) + AndroidColor.green(s) + AndroidColor.green(e) + AndroidColor.green(wP)) * edge).roundToInt().coerceIn(0, 255)
                                val b = (AndroidColor.blue(c) * center + (AndroidColor.blue(n) + AndroidColor.blue(s) + AndroidColor.blue(e) + AndroidColor.blue(wP)) * edge).roundToInt().coerceIn(0, 255)
                                out[y * w + x] = AndroidColor.argb(AndroidColor.alpha(c), r, g, b)
                            }
                        }
                        Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
                    }
                    else -> {
                        val w = src.width
                        val h = src.height
                        val pixels = IntArray(w * h)
                        src.getPixels(pixels, 0, w, 0, 0, w, h)
                        val ref = when (bgMode) {
                            "White" -> AndroidColor.WHITE
                            "Green Screen" -> AndroidColor.GREEN
                            else -> pixels[0]
                        }
                        val rr = AndroidColor.red(ref)
                        val rg = AndroidColor.green(ref)
                        val rb = AndroidColor.blue(ref)
                        val tolSq = bgTolerance * bgTolerance * 3
                        for (i in pixels.indices) {
                            val c = pixels[i]
                            if (bgMode == "Green Screen") {
                                val g = AndroidColor.green(c)
                                if (g > AndroidColor.red(c) + 30 && g > AndroidColor.blue(c) + 30 && g > 80) {
                                    pixels[i] = AndroidColor.TRANSPARENT
                                }
                            } else {
                                val dr = AndroidColor.red(c) - rr
                                val dg = AndroidColor.green(c) - rg
                                val db = AndroidColor.blue(c) - rb
                                if (dr * dr + dg * dg + db * db <= tolSq) {
                                    pixels[i] = AndroidColor.TRANSPARENT
                                }
                            }
                        }
                        Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
                    }
                }
            } finally {
                if (!src.isRecycled) src.recycle()
            }
        }
    }.value
}

@Composable
private fun BeforeAfterSplitCompareCard(
    beforeUri: String,
    beforeSizeBytes: Long,
    afterFile: GeneratedFile,
    onViewFile: (GeneratedFile) -> Unit,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit
) {
    val colors = ZeltonTheme.colors
    var splitFraction by remember(beforeUri, afterFile.filePath) { mutableFloatStateOf(0.5f) }

    ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
            ) {
                Icon(Icons.Rounded.Compare, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
                Text("Before / After Compare", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            }
            Text(
                text = "${(splitFraction * 100).roundToInt()}%",
                style = ZeltonMonoStyle,
                color = colors.primaryAccent
            )
        }

        if (beforeSizeBytes > 0L) {
            Spacer(Modifier.height(ZeltonSpacing.xs))
            Text(
                text = "Source ${SafFileHelper.formatBytes(beforeSizeBytes)} → Output ${SafFileHelper.formatBytes(afterFile.sizeBytes)}",
                style = ZeltonMonoStyle,
                color = colors.textSecondary
            )
        }

        Spacer(Modifier.height(ZeltonSpacing.sm))

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(ZeltonTheme.shapes.input)
                .background(colors.backgroundSecondary)
                .border(BorderStroke(ZeltonSpacing.borderWidth, colors.border), ZeltonTheme.shapes.input)
                .pointerInput(beforeUri, afterFile.filePath) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val w = size.width.coerceAtLeast(1)
                        splitFraction = (change.position.x / w).coerceIn(0.05f, 0.95f)
                    }
                }
        ) {
            val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val afterClipShape = remember(splitFraction) {
                GenericShape { size, _ ->
                    addRect(Rect(size.width * splitFraction, 0f, size.width, size.height))
                }
            }

            AsyncImage(
                model = Uri.parse(beforeUri),
                contentDescription = "Before",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            AsyncImage(
                model = File(afterFile.filePath),
                contentDescription = "After",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(afterClipShape)
            )

            val handleX = (widthPx * splitFraction).roundToInt()
            Box(
                modifier = Modifier
                    .offset { IntOffset(handleX - 1, 0) }
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(HoneyYellow)
            )
            Surface(
                shape = CircleShape,
                color = HoneyYellow,
                border = BorderStroke(1.5.dp, DeepEspresso),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset(handleX - 18, 0) }
                    .size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Drag split",
                        tint = DeepEspresso,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = colors.backgroundPrimary.copy(alpha = 0.86f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(ZeltonSpacing.sm)
            ) {
                Text(
                    text = "BEFORE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = HoneyYellow,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(ZeltonSpacing.sm)
            ) {
                Text(
                    text = "AFTER",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = DeepEspresso,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(Modifier.height(ZeltonSpacing.xs))
        Slider(
            value = splitFraction,
            onValueChange = { splitFraction = it.coerceIn(0.05f, 0.95f) },
            valueRange = 0.05f..0.95f,
            colors = SliderDefaults.colors(
                thumbColor = colors.primaryAccent,
                activeTrackColor = colors.primaryAccent,
                inactiveTrackColor = colors.border
            )
        )

        FileOutputActionRow(
            file = afterFile,
            onSave = { onSaveFile(afterFile) },
            onShare = { onShareFile(afterFile) },
            onView = { onViewFile(afterFile) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSwatchesCard(
    swatches: List<LiveSwatchInfo>,
    onCopyHex: (String) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    if (swatches.isEmpty()) return

    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Interactive Color Swatches", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text("Tap to copy #HEX", style = MaterialTheme.typography.labelSmall, color = colors.primaryAccent)
        }
        Spacer(Modifier.height(ZeltonSpacing.sm))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(ZeltonTheme.shapes.small)
        ) {
            swatches.forEach { sw ->
                Box(
                    modifier = Modifier
                        .weight(sw.sharePct.coerceAtLeast(5f))
                        .fillMaxHeight()
                        .background(Color(sw.colorInt))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCopyHex(sw.hex)
                        }
                )
            }
        }
        Spacer(Modifier.height(ZeltonSpacing.md))
        Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
            swatches.forEach { sw ->
                val wcag = max(sw.contrastWhite, sw.contrastBlack)
                val badge = when {
                    wcag >= 7f -> "AAA"
                    wcag >= 4.5f -> "AA"
                    else -> "Low"
                }
                val bestInkLabel = if (sw.contrastWhite >= sw.contrastBlack) "White ink" else "Black ink"
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCopyHex(sw.hex)
                    },
                    shape = ZeltonTheme.shapes.input,
                    color = colors.surfaceElevated,
                    border = BorderStroke(ZeltonSpacing.borderWidth, colors.borderSubtle)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(ZeltonSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(ZeltonTheme.shapes.small)
                                .background(Color(sw.colorInt))
                                .border(1.dp, colors.border, ZeltonTheme.shapes.small)
                        )
                        Spacer(Modifier.width(ZeltonSpacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${sw.hex} · ${String.format(Locale.US, "%.1f", sw.sharePct)}%",
                                style = ZeltonMonoStyle.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "${sw.rgbLabel} · $bestInkLabel ${String.format(Locale.US, "%.1f", wcag)}:1 ($badge)",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy ${sw.hex}",
                            tint = colors.primaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ImageStudioProPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onPickSingleFile: (Array<String>) -> Unit,
    onPickMultiFiles: (Array<String>) -> Unit,
    onRemoveFile: (String) -> Unit,
    onMoveFile: (Int, Int) -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onCopyText: (String) -> Unit,
    onExportText: (ToolExecutionResult.TextOutput) -> Unit,
    onShareText: (ToolExecutionResult.TextOutput) -> Unit,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit,
    onSaveAllToNewFolder: (List<GeneratedFile>, String) -> Unit,
    onDownloadAllAsZip: (List<GeneratedFile>, String) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val selected = state.selectedFiles.firstOrNull()
    val dims = rememberImageDimensions(selected?.uriString)

    val isMulti = def.inputType == ToolInputType.MULTI_IMAGE
    val supportsBeforeAfter = def.inputType in setOf(ToolInputType.IMAGE, ToolInputType.MULTI_IMAGE) &&
        def.outputType in setOf(ToolOutputType.IMAGE, ToolOutputType.MULTI_IMAGE) &&
        def.id !in setOf("image_stitch", "image_contact_sheet", "image_palette", "image_favicon_gen", "image_app_icon_gen", "image_passport_photo")

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        // 1. Input Section
        when (def.inputType) {
            ToolInputType.IMAGE, ToolInputType.MULTI_IMAGE -> {
                WorkbenchFileQueueCard(
                    title = if (isMulti) "Image Queue" else "Source Image",
                    files = state.selectedFiles,
                    isMulti = isMulti,
                    emptyHint = if (isMulti) "Add one or more images (dragless reorder supported)" else "Choose a photo from your device to inspect & edit locally",
                    pickLabel = if (isMulti) "Select Images" else "Choose Image",
                    mimeFilters = arrayOf("image/*"),
                    showImageThumbs = true,
                    onPickSingleFile = onPickSingleFile,
                    onPickMultiFiles = onPickMultiFiles,
                    onRemoveFile = onRemoveFile,
                    onMoveFile = if (isMulti) onMoveFile else null,
                    trailingBadge = if (def.id == "image_to_pdf" && state.selectedFiles.isNotEmpty()) "${state.selectedFiles.size} page(s)" else null
                )
            }
            ToolInputType.TEXT -> {
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Notes Text", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        if (def.sampleInput != null) {
                            ZeltonTextButton(
                                text = "Sample",
                                onClick = {
                                    val sample = def.sampleInput.orEmpty()
                                    onTextFieldValueChange(TextFieldValue(sample))
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    OutlinedTextField(
                        value = textFieldValue,
                        onValueChange = onTextFieldValueChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        placeholder = { Text("Type or paste study notes to render on styled paper…", color = colors.textMuted) },
                        shape = ZeltonTheme.shapes.input,
                        colors = workbenchFieldColors()
                    )
                }
            }
            ToolInputType.NONE -> Unit
            else -> Unit
        }

        // 2. Live Preview & Tool-Specific Controls
        when (def.id) {
            "image_convert" -> {
                val fmt = state.options["format"] ?: "PNG"
                val quality = (state.options["quality"]?.toFloatOrNull() ?: 90f).coerceIn(20f, 100f)
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Target Format", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        listOf("PNG", "JPEG", "WEBP").forEach { choice ->
                            ZeltonCategoryChip(
                                label = choice,
                                selected = fmt == choice,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOptionChanged("format", choice)
                                }
                            )
                        }
                    }
                    if (fmt != "PNG") {
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        ZeltonSlider(
                            label = "Encoding Quality",
                            value = quality,
                            onValueChange = { onOptionChanged("quality", it.roundToInt().toString()) },
                            valueRange = 20f..100f,
                            step = 5f,
                            unit = "%"
                        )
                    }
                }
            }

            "image_resize" -> {
                val widthStr = state.options["width"] ?: "1080"
                val heightStr = state.options["height"].orEmpty()
                val keepAspect = state.options["keepAspect"]?.toBooleanStrictOrNull() ?: true
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Resize Dimensions", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        listOf("480", "720", "1080", "1920").forEach { px ->
                            ZeltonCategoryChip(
                                label = "${px}px",
                                selected = widthStr == px,
                                onClick = { onOptionChanged("width", px) }
                            )
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    Row(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        WorkbenchTextInputField(
                            value = widthStr,
                            onValueChange = { onOptionChanged("width", it) },
                            label = "Width (px)",
                            keyboardType = KeyboardType.Number,
                            mono = true,
                            modifier = Modifier.weight(1f)
                        )
                        WorkbenchTextInputField(
                            value = heightStr,
                            onValueChange = { onOptionChanged("height", it) },
                            label = if (keepAspect) "Height (Auto)" else "Height (px)",
                            keyboardType = KeyboardType.Number,
                            mono = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    WorkbenchSwitchRow(
                        title = "Preserve aspect ratio",
                        checked = keepAspect,
                        onToggle = { onOptionChanged("keepAspect", it.toString()) }
                    )
                    val targetW = widthStr.toIntOrNull()?.takeIf { it > 0 }
                    if (dims != null && targetW != null) {
                        val targetH = if (!keepAspect && (heightStr.toIntOrNull() ?: 0) > 0) {
                            heightStr.toInt()
                        } else {
                            ((targetW.toDouble() / dims.width.coerceAtLeast(1)) * dims.height).roundToInt().coerceAtLeast(1)
                        }
                        Spacer(Modifier.height(ZeltonSpacing.xs))
                        Text(
                            text = "Preview target: ${dims.width}×${dims.height} → ${targetW}×${targetH} px",
                            style = ZeltonMonoStyle,
                            color = colors.primaryAccent
                        )
                    }
                }
            }

            "image_social_resizer" -> {
                val preset = state.options["preset"] ?: "YouTube Thumbnail (1280×720)"
                val fitMode = state.options["fitMode"] ?: "Center Crop (Fill)"
                val (tw, th) = when {
                    preset.contains("1080×1080") -> 1080 to 1080
                    preset.contains("1080×1350") -> 1080 to 1350
                    preset.contains("1080×1920") -> 1080 to 1920
                    preset.contains("1200×627") -> 1200 to 627
                    preset.contains("1600×900") -> 1600 to 900
                    else -> 1280 to 720
                }
                val presets = listOf(
                    "Instagram Square (1080×1080)",
                    "Instagram Portrait (1080×1350)",
                    "Instagram Story / Reel (1080×1920)",
                    "YouTube Thumbnail (1280×720)",
                    "LinkedIn Link (1200×627)",
                    "X / Twitter Post (1600×900)"
                )
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Social Platform Preset", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        presets.forEach { p ->
                            ZeltonCategoryChip(
                                label = p.substringBefore(" ("),
                                selected = preset == p,
                                onClick = { onOptionChanged("preset", p) }
                            )
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    Text("Framing Mode", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        listOf("Center Crop (Fill)", "Fit with Padding").forEach { fm ->
                            ZeltonCategoryChip(
                                label = fm,
                                selected = fitMode == fm,
                                onClick = { onOptionChanged("fitMode", fm) }
                            )
                        }
                    }
                    if (selected != null) {
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(ZeltonTheme.shapes.input)
                                .background(colors.backgroundSecondary),
                            contentAlignment = Alignment.Center
                        ) {
                            val boxRatio = (tw.toFloat() / th).coerceIn(0.45f, 2.2f)
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight(0.88f)
                                    .aspectRatio(boxRatio)
                                    .clip(ZeltonTheme.shapes.small)
                                    .background(Color(0xFF12161F))
                                    .border(2.dp, colors.primaryAccent, ZeltonTheme.shapes.small)
                            ) {
                                AsyncImage(
                                    model = Uri.parse(selected.uriString),
                                    contentDescription = selected.displayName,
                                    contentScale = if (fitMode.startsWith("Fit")) ContentScale.Fit else ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Spacer(Modifier.height(ZeltonSpacing.xs))
                        Text("Output frame: ${tw}×${th} px", style = ZeltonMonoStyle, color = colors.primaryAccent)
                    }
                }
            }

            "image_rotate" -> {
                val angle = state.options["angle"] ?: "90°"
                val deg = angle.removeSuffix("°").trim().toFloatOrNull() ?: 90f
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Rotation Dial", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(angle, style = ZeltonMonoStyle, color = colors.primaryAccent)
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
                    ) {
                        val accent = colors.primaryAccent
                        val track = colors.border
                        Canvas(modifier = Modifier.size(64.dp)) {
                            drawCircle(color = track, style = Stroke(width = 4.dp.toPx()))
                            val rad = Math.toRadians((deg - 90.0))
                            val r = size.minDimension * 0.36f
                            val end = Offset(
                                center.x + (kotlin.math.cos(rad) * r).toFloat(),
                                center.y + (kotlin.math.sin(rad) * r).toFloat()
                            )
                            drawLine(color = accent, start = center, end = end, strokeWidth = 3.dp.toPx())
                            drawCircle(color = accent, radius = 5.dp.toPx(), center = end)
                        }
                        FlowRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                        ) {
                            listOf("90°", "180°", "270°", "45°").forEach { a ->
                                ZeltonCategoryChip(
                                    label = a,
                                    selected = angle == a,
                                    onClick = { onOptionChanged("angle", a) }
                                )
                            }
                        }
                    }
                    if (selected != null) {
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(ZeltonTheme.shapes.input)
                                .background(colors.backgroundSecondary),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = Uri.parse(selected.uriString),
                                contentDescription = selected.displayName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize(0.85f)
                                    .graphicsLayer { rotationZ = deg }
                            )
                        }
                    }
                }
            }

            "image_flip" -> {
                val dir = state.options["direction"] ?: "Horizontal"
                val flipX = if (dir == "Horizontal" || dir == "Both") -1f else 1f
                val flipY = if (dir == "Vertical" || dir == "Both") -1f else 1f
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Mirror Axis", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        listOf("Horizontal", "Vertical", "Both").forEach { d ->
                            ZeltonCategoryChip(
                                label = d,
                                selected = dir == d,
                                onClick = { onOptionChanged("direction", d) }
                            )
                        }
                    }
                    if (selected != null) {
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        AsyncImage(
                            model = Uri.parse(selected.uriString),
                            contentDescription = selected.displayName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(ZeltonTheme.shapes.input)
                                .background(colors.backgroundSecondary)
                                .graphicsLayer {
                                    scaleX = flipX
                                    scaleY = flipY
                                }
                        )
                    }
                }
            }

            "image_grayscale", "image_sepia" -> {
                if (selected != null) {
                    val filter = remember(def.id) {
                        if (def.id == "image_grayscale") {
                            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                        } else {
                            ColorFilter.colorMatrix(
                                ColorMatrix(
                                    floatArrayOf(
                                        0.393f, 0.769f, 0.189f, 0f, 0f,
                                        0.349f, 0.686f, 0.168f, 0f, 0f,
                                        0.272f, 0.534f, 0.131f, 0f, 0f,
                                        0f, 0f, 0f, 1f, 0f
                                    )
                                )
                            )
                        }
                    }
                    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (def.id == "image_grayscale") "Live Monochrome Preview" else "Live Sepia Tone Preview",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(ZeltonSpacing.sm))
                        AsyncImage(
                            model = Uri.parse(selected.uriString),
                            contentDescription = selected.displayName,
                            contentScale = ContentScale.Fit,
                            colorFilter = filter,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .clip(ZeltonTheme.shapes.input)
                                .background(colors.backgroundSecondary)
                        )
                    }
                }
            }

            "image_pixelate", "image_blur", "image_sharpen", "image_bg_remove" -> {
                val block = (state.options["block"]?.toFloatOrNull() ?: 16f).coerceIn(4f, 64f)
                val radius = (state.options["radius"]?.toFloatOrNull() ?: 6f).coerceIn(2f, 20f)
                val amount = (state.options["amount"]?.toFloatOrNull() ?: 0.8f).coerceIn(0.3f, 2.0f)
                val bgMode = state.options["mode"] ?: "Auto Corner"
                val bgTol = (state.options["tolerance"]?.toFloatOrNull() ?: 45f).coerceIn(10f, 120f)

                val liveBmp = rememberLiveImageEffectBitmap(
                    uriString = selected?.uriString,
                    toolId = def.id,
                    blockSize = block.roundToInt(),
                    blurRadius = radius.roundToInt(),
                    sharpenAmount = amount,
                    bgMode = bgMode,
                    bgTolerance = bgTol.roundToInt()
                )

                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Effect Controls", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    when (def.id) {
                        "image_pixelate" -> {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                                listOf("Subtle (8px)" to "8", "Mosaic (16px)" to "16", "Heavy (36px)" to "36").forEach { (lbl, v) ->
                                    ZeltonCategoryChip(label = lbl, selected = block.roundToInt().toString() == v, onClick = { onOptionChanged("block", v) })
                                }
                            }
                            Spacer(Modifier.height(ZeltonSpacing.sm))
                            ZeltonSlider(
                                label = "Block Size",
                                value = block,
                                onValueChange = { onOptionChanged("block", it.roundToInt().toString()) },
                                valueRange = 4f..64f,
                                step = 4f,
                                unit = " px"
                            )
                        }
                        "image_blur" -> {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                                listOf("Soft (3px)" to "3", "Medium (6px)" to "6", "Privacy (14px)" to "14").forEach { (lbl, v) ->
                                    ZeltonCategoryChip(label = lbl, selected = radius.roundToInt().toString() == v, onClick = { onOptionChanged("radius", v) })
                                }
                            }
                            Spacer(Modifier.height(ZeltonSpacing.sm))
                            ZeltonSlider(
                                label = "Blur Radius",
                                value = radius,
                                onValueChange = { onOptionChanged("radius", it.roundToInt().toString()) },
                                valueRange = 2f..20f,
                                step = 1f,
                                unit = " px"
                            )
                        }
                        "image_sharpen" -> {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                                listOf("Subtle (0.4)" to "0.4", "Crisp (0.8)" to "0.8", "Strong (1.6)" to "1.6").forEach { (lbl, v) ->
                                    ZeltonCategoryChip(label = lbl, selected = String.format(Locale.US, "%.1f", amount) == v, onClick = { onOptionChanged("amount", v) })
                                }
                            }
                            Spacer(Modifier.height(ZeltonSpacing.sm))
                            ZeltonSlider(
                                label = "Sharpen Strength",
                                value = amount,
                                onValueChange = { onOptionChanged("amount", String.format(Locale.US, "%.1f", it)) },
                                valueRange = 0.3f..2.0f,
                                step = 0.1f
                            )
                        }
                        "image_bg_remove" -> {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                            ) {
                                listOf("Auto Corner", "White", "Green Screen").forEach { m ->
                                    ZeltonCategoryChip(label = m, selected = bgMode == m, onClick = { onOptionChanged("mode", m) })
                                }
                            }
                            Spacer(Modifier.height(ZeltonSpacing.sm))
                            ZeltonSlider(
                                label = "Color Tolerance",
                                value = bgTol,
                                onValueChange = { onOptionChanged("tolerance", it.roundToInt().toString()) },
                                valueRange = 10f..120f,
                                step = 5f
                            )
                            Text(
                                text = "Threshold: ${bgTol.roundToInt()} · Mode: $bgMode · Transparent PNG cutout",
                                style = ZeltonMonoStyle,
                                color = colors.textSecondary
                            )
                        }
                    }

                    if (liveBmp != null) {
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        Text("Live Preview", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        Spacer(Modifier.height(ZeltonSpacing.xs))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(ZeltonTheme.shapes.input)
                                .background(colors.backgroundSecondary),
                            contentAlignment = Alignment.Center
                        ) {
                            if (def.id == "image_bg_remove") {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val cell = 14.dp.toPx()
                                    val cols = (size.width / cell).toInt() + 1
                                    val rows = (size.height / cell).toInt() + 1
                                    for (r in 0 until rows) {
                                        for (c in 0 until cols) {
                                            drawRect(
                                                color = if ((r + c) % 2 == 0) Color(0xFF2B2B30) else Color(0xFF3A3A40),
                                                topLeft = Offset(c * cell, r * cell),
                                                size = Size(cell, cell)
                                            )
                                        }
                                    }
                                }
                            }
                            Image(
                                bitmap = liveBmp.asImageBitmap(),
                                contentDescription = "Live preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            "image_color_extract", "image_palette" -> {
                val count = if (def.id == "image_palette") 5 else (state.options["count"]?.toFloatOrNull() ?: 6f).roundToInt().coerceIn(3, 10)
                if (def.id == "image_color_extract") {
                    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                        ZeltonSlider(
                            label = "Colors to Extract",
                            value = count.toFloat(),
                            onValueChange = { onOptionChanged("count", it.roundToInt().toString()) },
                            valueRange = 3f..10f,
                            step = 1f
                        )
                    }
                }
                val swatches = rememberLiveColorSwatches(selected?.uriString, count)
                ColorSwatchesCard(swatches = swatches, onCopyHex = onCopyText)
            }

            "image_metadata" -> {
                val stripExif = state.options["stripExif"]?.toBooleanStrictOrNull() ?: false
                val exifPairs = rememberExifTagPairs(selected?.uriString)
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    WorkbenchSwitchRow(
                        title = "Export metadata-clean copy",
                        subtitle = "Strip camera, lens & GPS EXIF tags into a clean JPEG",
                        checked = stripExif,
                        onToggle = { onOptionChanged("stripExif", it.toString()) }
                    )
                    if (selected != null) {
                        Spacer(Modifier.height(ZeltonSpacing.sm))
                        Text("Live EXIF Tags (${exifPairs.size})", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Spacer(Modifier.height(ZeltonSpacing.xs))
                        if (exifPairs.isEmpty()) {
                            Text("No EXIF camera tags detected on the first image.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                                exifPairs.forEach { (k, v) ->
                                    Surface(
                                        shape = ZeltonTheme.shapes.small,
                                        color = colors.surfaceElevated
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = ZeltonSpacing.sm, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(k, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                            Text(v, style = ZeltonMonoStyle, color = colors.primaryAccent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "image_id_photo", "image_passport_photo" -> {
                val isPassport = def.id == "image_passport_photo"
                val key = if (isPassport) "standard" else "preset"
                val choices = if (isPassport) {
                    listOf("US 2×2 in (600×600 px)", "India / UK / EU 35×45 mm (413×531 px)", "China 33×48 mm (390×567 px)")
                } else {
                    listOf("35×45 mm (413×531 px)", "25×35 mm (295×413 px)", "1×1 in Square (300×300 px)")
                }
                val current = state.options[key] ?: choices.first()
                val ratio = when {
                    current.contains("1×1") || current.contains("2×2") -> 1f
                    current.contains("33×48") -> 390f / 567f
                    current.contains("25×35") -> 295f / 413f
                    else -> 413f / 531f
                }

                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text(if (isPassport) "Country Standard" else "ID Size Preset", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        choices.forEach { ch ->
                            ZeltonCategoryChip(label = ch.substringBefore(" ("), selected = current == ch, onClick = { onOptionChanged(key, ch) })
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    if (isPassport) {
                        val printSheet = state.options["printSheet"]?.toBooleanStrictOrNull() ?: true
                        WorkbenchSwitchRow(
                            title = "Also generate 4×6 inch printable sheet",
                            subtitle = "300 DPI multi-photo print sheet (1800×1200 px)",
                            checked = printSheet,
                            onToggle = { onOptionChanged("printSheet", it.toString()) }
                        )
                    } else {
                        val bg = state.options["bg"] ?: "White"
                        Text("Border / Backdrop", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                        Spacer(Modifier.height(ZeltonSpacing.xs))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                            listOf("White", "Light Blue", "Light Gray").forEach { b ->
                                ZeltonCategoryChip(label = b, selected = bg == b, onClick = { onOptionChanged("bg", b) })
                            }
                        }
                    }
                    if (selected != null) {
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(ZeltonTheme.shapes.input)
                                .background(colors.backgroundSecondary),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight(0.88f)
                                    .aspectRatio(ratio)
                                    .clip(ZeltonTheme.shapes.small)
                                    .border(2.dp, colors.primaryAccent, ZeltonTheme.shapes.small)
                            ) {
                                AsyncImage(
                                    model = Uri.parse(selected.uriString),
                                    contentDescription = selected.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                val guideColor = colors.primaryAccent
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawOval(
                                        color = guideColor.copy(alpha = 0.85f),
                                        topLeft = Offset(size.width * 0.22f, size.height * 0.14f),
                                        size = Size(size.width * 0.56f, size.height * 0.52f),
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                    drawLine(
                                        color = guideColor.copy(alpha = 0.55f),
                                        start = Offset(0f, size.height * 0.40f),
                                        end = Offset(size.width, size.height * 0.40f),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(ZeltonSpacing.xs))
                        Text("300 DPI Crop Guide · $current", style = ZeltonMonoStyle, color = colors.primaryAccent)
                    }
                }
            }

            "image_favicon_gen", "image_app_icon_gen" -> {
                val isAppIcon = def.id == "image_app_icon_gen"
                val rounded = state.options["rounded"]?.toBooleanStrictOrNull() ?: false
                val sizes = if (isAppIcon) {
                    listOf("mdpi" to 48, "hdpi" to 72, "xhdpi" to 96, "xxhdpi" to 144, "xxxhdpi" to 192, "Play" to 512)
                } else {
                    listOf("16" to 16, "32" to 32, "48" to 48, "180" to 180, "192" to 192)
                }
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isAppIcon) "Android Launcher Density Matrix" else "Web Favicon Matrix",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    if (isAppIcon) {
                        Spacer(Modifier.height(ZeltonSpacing.sm))
                        WorkbenchSwitchRow(
                            title = "Apply rounded icon mask",
                            checked = rounded,
                            onToggle = { onOptionChanged("rounded", it.toString()) }
                        )
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.md),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        sizes.forEach { (tag, px) ->
                            val previewDp = when {
                                px <= 32 -> 28.dp
                                px <= 72 -> 38.dp
                                px <= 144 -> 48.dp
                                else -> 60.dp
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(previewDp)
                                        .clip(if (isAppIcon && rounded) CircleShape else ZeltonTheme.shapes.small)
                                        .background(colors.surfaceElevated)
                                        .border(1.dp, colors.border, if (isAppIcon && rounded) CircleShape else ZeltonTheme.shapes.small),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected != null) {
                                        AsyncImage(
                                            model = Uri.parse(selected.uriString),
                                            contentDescription = tag,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Image, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("${px}px", style = ZeltonMonoStyle.copy(fontSize = 11.sp), color = colors.textPrimary)
                                Text(tag, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }

            "image_stitch" -> {
                val direction = state.options["direction"] ?: "Vertical"
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Stitch Orientation", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("Vertical", "Horizontal").forEach { d ->
                            ZeltonCategoryChip(label = d, selected = direction == d, onClick = { onOptionChanged("direction", d) })
                        }
                    }
                }
            }

            "image_contact_sheet" -> {
                val cols = (state.options["columns"]?.toFloatOrNull() ?: 3f).coerceIn(2f, 5f)
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Grid Columns", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        (2..5).forEach { c ->
                            ZeltonCategoryChip(label = "$c Cols", selected = cols.roundToInt() == c, onClick = { onOptionChanged("columns", c.toString()) })
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    ZeltonSlider(
                        label = "Columns",
                        value = cols,
                        onValueChange = { onOptionChanged("columns", it.roundToInt().toString()) },
                        valueRange = 2f..5f,
                        step = 1f
                    )
                }
            }

            "image_dpi_calc" -> {
                val wPxStr = state.options["widthPx"] ?: "2400"
                val hPxStr = state.options["heightPx"] ?: "3000"
                val dpiStr = state.options["dpi"] ?: "300"
                val w = wPxStr.toDoubleOrNull()?.takeIf { it > 0 }
                val h = hPxStr.toDoubleOrNull()?.takeIf { it > 0 }
                val dpi = dpiStr.toDoubleOrNull()?.takeIf { it > 0 }

                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Pixel & Print Inputs", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("72", "150", "300", "600").forEach { d ->
                            ZeltonCategoryChip(label = "$d DPI", selected = dpiStr == d, onClick = { onOptionChanged("dpi", d) })
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    Row(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        WorkbenchTextInputField(wPxStr, { onOptionChanged("widthPx", it) }, "Width (px)", keyboardType = KeyboardType.Number, mono = true, modifier = Modifier.weight(1f))
                        WorkbenchTextInputField(hPxStr, { onOptionChanged("heightPx", it) }, "Height (px)", keyboardType = KeyboardType.Number, mono = true, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    WorkbenchTextInputField(dpiStr, { onOptionChanged("dpi", it) }, "Target DPI / PPI", keyboardType = KeyboardType.Number, mono = true)
                }

                if (w != null && h != null && dpi != null) {
                    val inW = w / dpi; val inH = h / dpi
                    val cmW = inW * 2.54; val cmH = inH * 2.54
                    val mp = (w * h) / 1_000_000.0
                    val summary = "${String.format(Locale.US, "%.2f × %.2f", inW, inH)} in (${String.format(Locale.US, "%.2f × %.2f", cmW, cmH)} cm) @ ${dpi.toInt()} DPI"
                    ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Live Print Dimensions", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            IconButton(onClick = { onCopyText(summary) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent)
                            }
                        }
                        Spacer(Modifier.height(ZeltonSpacing.sm))
                        Text(
                            text = "${String.format(Locale.US, "%.2f × %.2f", inW, inH)} inches",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.primaryAccent
                        )
                        Spacer(Modifier.height(ZeltonSpacing.xs))
                        Text(
                            text = "${String.format(Locale.US, "%.2f × %.2f", cmW, cmH)} cm · ${String.format(Locale.US, "%.0f × %.0f", cmW * 10, cmH * 10)} mm · ${String.format(Locale.US, "%.2f", mp)} MP",
                            style = ZeltonMonoStyle,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            "image_aspect_ratio" -> {
                val wStr = state.options["width"] ?: "1920"
                val hStr = state.options["height"] ?: "1080"
                val nwStr = state.options["newWidth"] ?: "1280"
                val w = wStr.toIntOrNull()?.takeIf { it > 0 }
                val h = hStr.toIntOrNull()?.takeIf { it > 0 }
                val nw = nwStr.toIntOrNull()?.takeIf { it > 0 }

                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Resolution Presets", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        listOf("1920×1080" to ("1920" to "1080"), "1080×1920" to ("1080" to "1920"), "1080×1080" to ("1080" to "1080"), "1600×1200" to ("1600" to "1200")).forEach { (lbl, pair) ->
                            ZeltonCategoryChip(
                                label = lbl,
                                selected = wStr == pair.first && hStr == pair.second,
                                onClick = {
                                    onOptionChanged("width", pair.first)
                                    onOptionChanged("height", pair.second)
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    Row(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        WorkbenchTextInputField(wStr, { onOptionChanged("width", it) }, "Width", keyboardType = KeyboardType.Number, mono = true, modifier = Modifier.weight(1f))
                        WorkbenchTextInputField(hStr, { onOptionChanged("height", it) }, "Height", keyboardType = KeyboardType.Number, mono = true, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    WorkbenchTextInputField(nwStr, { onOptionChanged("newWidth", it) }, "Scale to Target Width (optional)", keyboardType = KeyboardType.Number, mono = true)
                }

                if (w != null && h != null) {
                    fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
                    val g = gcd(w, h)
                    val rw = w / g; val rh = h / g
                    val dec = w.toDouble() / h
                    val scaledH = nw?.let { (it / dec).roundToInt().coerceAtLeast(1) }
                    val ratioLabel = "$rw:$rh"
                    ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Live Aspect Ratio", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            IconButton(onClick = { onCopyText(ratioLabel) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy ratio", tint = colors.primaryAccent)
                            }
                        }
                        Text(ratioLabel, style = MaterialTheme.typography.headlineMedium, color = colors.primaryAccent)
                        Text(
                            text = "Decimal ${String.format(Locale.US, "%.4f", dec)}:1 · ${if (w > h) "Landscape" else if (h > w) "Portrait" else "Square"}" +
                                (if (nw != null && scaledH != null) " · Scaled: ${nw}×${scaledH} px" else ""),
                            style = ZeltonMonoStyle,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            "image_handwriting_preview" -> {
                val style = state.options["style"] ?: "Cursive Script"
                val paper = state.options["paper"] ?: "Ruled Notebook"
                val ink = state.options["ink"] ?: "Blue Pen"
                val paperBg = when (paper) {
                    "Cream Parchment" -> Color(0xFFFAF3E0)
                    "Plain White" -> Color.White
                    else -> Color(0xFFFCFCFA)
                }
                val inkColor = when (ink) {
                    "Black Ink" -> Color(0xFF18181B)
                    "Sepia Ink" -> Color(0xFF5C3A21)
                    else -> Color(0xFF193A96)
                }
                val fontFamily = when (style) {
                    "Classic Serif" -> FontFamily.Serif
                    "Clean Sans" -> FontFamily.SansSerif
                    "Monospace Lab" -> FontFamily.Monospace
                    else -> FontFamily.Cursive
                }

                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Script, Paper & Ink", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm), verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("Cursive Script", "Classic Serif", "Clean Sans", "Monospace Lab").forEach { s ->
                            ZeltonCategoryChip(label = s, selected = style == s, onClick = { onOptionChanged("style", s) })
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm), verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("Ruled Notebook", "Cream Parchment", "Grid Paper", "Plain White").forEach { p ->
                            ZeltonCategoryChip(label = p, selected = paper == p, onClick = { onOptionChanged("paper", p) })
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm), verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("Blue Pen", "Black Ink", "Sepia Ink").forEach { i ->
                            ZeltonCategoryChip(label = i, selected = ink == i, onClick = { onOptionChanged("ink", i) })
                        }
                    }

                    Spacer(Modifier.height(ZeltonSpacing.md))
                    Text("Live Paper Preview", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(ZeltonTheme.shapes.input)
                            .background(paperBg)
                            .border(BorderStroke(1.dp, colors.border), ZeltonTheme.shapes.input)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            if (paper == "Ruled Notebook") {
                                val step = 28.dp.toPx()
                                var y = 26.dp.toPx()
                                while (y < size.height) {
                                    drawLine(Color(0xFFBAD6F7), Offset(16f, y), Offset(size.width - 16f, y), 1.5f)
                                    y += step
                                }
                                drawLine(Color(0xFFEF9A9A), Offset(36.dp.toPx(), 12f), Offset(36.dp.toPx(), size.height - 12f), 2f)
                            } else if (paper == "Grid Paper") {
                                val step = 22.dp.toPx()
                                var x = 16f
                                while (x < size.width) { drawLine(Color(0xFFDCE4EE), Offset(x, 0f), Offset(x, size.height), 1.5f); x += step }
                                var y = 16f
                                while (y < size.height) { drawLine(Color(0xFFDCE4EE), Offset(0f, y), Offset(size.width, y), 1.5f); y += step }
                            }
                        }
                        Text(
                            text = textFieldValue.text.ifBlank { "Your styled notes appear here…" },
                            color = inkColor,
                            fontFamily = fontFamily,
                            fontStyle = if (style == "Classic Serif") FontStyle.Italic else FontStyle.Normal,
                            fontSize = 18.sp,
                            lineHeight = 28.sp,
                            modifier = Modifier.padding(
                                start = if (paper == "Ruled Notebook") 46.dp else 18.dp,
                                end = 16.dp,
                                top = 14.dp,
                                bottom = 14.dp
                            )
                        )
                    }
                }
            }

            "image_certificate_gen" -> {
                val recipient = state.options["recipient"] ?: "Aarav Kulkarni"
                val title = state.options["title"] ?: "Certificate of Achievement"
                val reason = state.options["reason"] ?: "Completing the Kotlin & Mobile Engineering Workshop"
                val issuer = state.options["issuer"] ?: "Zelton Academy"
                val date = state.options["date"] ?: "2026-12-21"

                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Certificate Details", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    WorkbenchTextInputField(recipient, { onOptionChanged("recipient", it) }, "Recipient Name")
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    WorkbenchTextInputField(title, { onOptionChanged("title", it) }, "Certificate Title")
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    WorkbenchTextInputField(reason, { onOptionChanged("reason", it) }, "Awarded For", singleLine = false, maxLines = 3)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Row(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        WorkbenchTextInputField(issuer, { onOptionChanged("issuer", it) }, "Issuer", modifier = Modifier.weight(1f))
                        WorkbenchTextInputField(date, { onOptionChanged("date", it) }, "Date", mono = true, modifier = Modifier.weight(1f))
                    }

                    Spacer(Modifier.height(ZeltonSpacing.md))
                    Text("Live Certificate Mockup", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1600f / 1120f)
                            .clip(ZeltonTheme.shapes.input)
                            .background(Color(0xFFFDFBF0))
                            .border(4.dp, Color(0xFFD97706), ZeltonTheme.shapes.input)
                            .padding(8.dp)
                            .border(1.5.dp, Color(0xFF1E293B))
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = title.uppercase(Locale.ROOT).ifBlank { "CERTIFICATE" },
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color(0xFF1E293B),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "IS PROUDLY PRESENTED TO",
                                fontSize = 9.sp,
                                color = Color(0xFF64748B)
                            )
                            Text(
                                text = recipient.ifBlank { "Recipient" },
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontStyle = FontStyle.Italic,
                                fontSize = 20.sp,
                                color = Color(0xFFB45309),
                                textAlign = TextAlign.Center
                            )
                            HorizontalDivider(
                                modifier = Modifier.fillMaxWidth(0.55f),
                                thickness = 1.dp,
                                color = Color(0xFFD97706)
                            )
                            Text(
                                text = reason,
                                fontFamily = FontFamily.Serif,
                                fontSize = 11.sp,
                                color = Color(0xFF334155),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Issued by $issuer · $date",
                                fontSize = 9.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                    }
                }
            }
        }

        // 3. Primary Action CTA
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
            leadingIcon = Icons.Rounded.AutoFixHigh,
            modifier = Modifier.fillMaxWidth()
        )

        if (state.isRunning) {
            ZeltonLoadingState(
                title = "Processing ${def.name}…",
                subtitle = state.progressMessage.ifBlank { "Running locally on-device" },
                progress = state.progress
            )
        }

        // 4. Output Section (with Before/After Split Compare!)
        when (val res = state.result) {
            is ToolExecutionResult.Error -> ZeltonErrorBanner(message = res.message, line = res.line, column = res.column)
            is ToolExecutionResult.TextOutput -> WorkbenchTextResultCard(
                title = "Output",
                result = res,
                onCopyText = onCopyText,
                onExportText = onExportText,
                onShareText = onShareText
            )
            is ToolExecutionResult.FileOutput -> {
                val firstOut = res.files.firstOrNull()
                if (supportsBeforeAfter &&
                    selected != null &&
                    res.files.size == 1 &&
                    firstOut != null &&
                    firstOut.mimeType.startsWith("image/")
                ) {
                    if (res.stats.isNotEmpty()) StatSummaryStrip(stats = res.stats)
                    BeforeAfterSplitCompareCard(
                        beforeUri = selected.uriString,
                        beforeSizeBytes = selected.sizeBytes,
                        afterFile = firstOut,
                        onViewFile = onViewFile,
                        onSaveFile = onSaveFile,
                        onShareFile = onShareFile
                    )
                } else {
                    WorkbenchStandardFileResult(
                        def = def,
                        result = res,
                        onSaveFile = onSaveFile,
                        onShareFile = onShareFile,
                        onViewFile = onViewFile,
                        onSaveAllToNewFolder = onSaveAllToNewFolder,
                        onDownloadAllAsZip = onDownloadAllAsZip,
                        gridImages = def.id in setOf("image_favicon_gen", "image_app_icon_gen")
                    )
                }
            }
            null -> Unit
        }
    }
}

// ============================================================================
// 2. PDF & DOCUMENT PRO STUDIO (14 PDF + 6 Docs -> specialUiKey = "pdf_doc_pro")
// ============================================================================

private data class PdfProThumb(val pageNumber: Int, val bitmap: Bitmap)
private data class PdfProCarouselData(val totalPages: Int, val thumbs: List<PdfProThumb>)

@Composable
private fun rememberPdfProCarousel(uriString: String?): PdfProCarouselData? {
    val context = LocalContext.current
    return produceState<PdfProCarouselData?>(initialValue = null, uriString) {
        if (uriString.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriString)
                val pfd = if (uri.scheme == "file") {
                    ParcelFileDescriptor.open(File(uri.path ?: ""), ParcelFileDescriptor.MODE_READ_ONLY)
                } else {
                    context.contentResolver.openFileDescriptor(uri, "r")
                } ?: return@runCatching null
                pfd.use { fd ->
                    PdfRenderer(fd).use { renderer ->
                        val total = renderer.pageCount
                        val limit = total.coerceAtMost(12)
                        val list = ArrayList<PdfProThumb>(limit)
                        for (i in 0 until limit) {
                            renderer.openPage(i).use { page ->
                                val scale = (220f / page.width.coerceAtLeast(1)).coerceAtMost(2f)
                                val w = (page.width * scale).toInt().coerceAtLeast(1)
                                val h = (page.height * scale).toInt().coerceAtLeast(1)
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                AndroidCanvas(bmp).drawColor(AndroidColor.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                list.add(PdfProThumb(i + 1, bmp))
                            }
                        }
                        PdfProCarouselData(total, list)
                    }
                }
            }.getOrNull()
        }
    }.value
}

@Composable
private fun PdfThumbnailCarouselCard(
    carousel: PdfProCarouselData,
    firstPageRotationDeg: Float = 0f,
    watermarkPreviewText: String? = null,
    watermarkOpacity: Float = 0.25f,
    pageNumberBadgePreview: String? = null,
    pageNumberPosition: String? = null
) {
    val colors = ZeltonTheme.colors
    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("PDF Page Preview", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "${carousel.totalPages} page(s)",
                    style = ZeltonMonoStyle.copy(fontSize = 11.sp),
                    color = colors.primaryAccent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(Modifier.height(ZeltonSpacing.sm))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
        ) {
            carousel.thumbs.forEach { thumb ->
                Surface(
                    shape = ZeltonTheme.shapes.small,
                    color = colors.surfaceElevated,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier.width(106.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                                .clip(ZeltonTheme.shapes.small)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = thumb.bitmap.asImageBitmap(),
                                contentDescription = "Page ${thumb.pageNumber}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        if (firstPageRotationDeg != 0f) rotationZ = firstPageRotationDeg
                                    }
                            )
                            if (!watermarkPreviewText.isNullOrBlank()) {
                                Text(
                                    text = watermarkPreviewText,
                                    color = Color(0xFF7C5CFF).copy(alpha = watermarkOpacity.coerceIn(0.1f, 0.9f)),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.rotate(-35f)
                                )
                            }
                            if (!pageNumberBadgePreview.isNullOrBlank() && thumb.pageNumber == 1) {
                                val align = when {
                                    pageNumberPosition?.startsWith("Top") == true -> Alignment.TopEnd
                                    pageNumberPosition?.contains("Right") == true -> Alignment.BottomEnd
                                    else -> Alignment.BottomCenter
                                }
                                Surface(
                                    color = colors.backgroundPrimary.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier
                                        .align(align)
                                        .padding(4.dp)
                                ) {
                                    Text(
                                        text = pageNumberBadgePreview,
                                        style = ZeltonMonoStyle.copy(fontSize = 8.sp),
                                        color = colors.primaryAccent,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Page ${thumb.pageNumber}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

private fun formatDocCitation(
    style: String,
    sourceType: String,
    author: String,
    title: String,
    container: String,
    year: String,
    extra: String
): String {
    val cleanAuthor = author.trim().ifBlank { "Unknown Author" }
    val cleanTitle = title.trim().ifBlank { "Untitled" }
    val cleanContainer = container.trim().ifBlank { "Publisher" }
    val cleanYear = year.trim().ifBlank { "n.d." }
    val cleanExtra = extra.trim()
    val extraSuffix = if (cleanExtra.isNotEmpty()) " $cleanExtra." else ""
    return when (style) {
        "APA 7" -> "$cleanAuthor ($cleanYear). $cleanTitle. $cleanContainer.$extraSuffix".replace("..", ".")
        "MLA 9" -> {
            val formattedTitle = if (sourceType == "Book") cleanTitle else "\"$cleanTitle.\""
            "$cleanAuthor. $formattedTitle $cleanContainer, $cleanYear${if (cleanExtra.isNotEmpty()) ", $cleanExtra" else ""}."
        }
        "Chicago 17" -> "$cleanAuthor. $cleanYear. \"$cleanTitle.\" $cleanContainer${if (cleanExtra.isNotEmpty()) ", $cleanExtra" else ""}."
        "IEEE" -> "$cleanAuthor, \"$cleanTitle,\" $cleanContainer, $cleanYear${if (cleanExtra.isNotEmpty()) ", $cleanExtra" else ""}."
        "Harvard" -> "$cleanAuthor ($cleanYear) '$cleanTitle', $cleanContainer${if (cleanExtra.isNotEmpty()) ", $cleanExtra" else ""}."
        else -> {
            val key = cleanAuthor.substringBefore(',').lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "") + cleanYear
            val entryType = when (sourceType) {
                "Book" -> "@book"
                "Website" -> "@misc"
                else -> "@article"
            }
            "$entryType{$key,\n  author = {$cleanAuthor},\n  title = {$cleanTitle},\n  journal = {$cleanContainer},\n  year = {$cleanYear},\n  note = {$cleanExtra}\n}"
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PdfDocStudioProPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onPickSingleFile: (Array<String>) -> Unit,
    onPickMultiFiles: (Array<String>) -> Unit,
    onRemoveFile: (String) -> Unit,
    onMoveFile: (Int, Int) -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onCopyText: (String) -> Unit,
    onExportText: (ToolExecutionResult.TextOutput) -> Unit,
    onShareText: (ToolExecutionResult.TextOutput) -> Unit,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit,
    onSaveAllToNewFolder: (List<GeneratedFile>, String) -> Unit,
    onDownloadAllAsZip: (List<GeneratedFile>, String) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val selected = state.selectedFiles.firstOrNull()

    val isSinglePdf = def.inputType == ToolInputType.PDF
    val pdfCarousel = if (isSinglePdf) rememberPdfProCarousel(selected?.uriString) else null

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        // 1. Input Picker
        when (def.inputType) {
            ToolInputType.PDF -> {
                WorkbenchFileQueueCard(
                    title = "PDF Document",
                    files = state.selectedFiles,
                    isMulti = false,
                    emptyHint = "Choose a PDF from your device to inspect pages & process locally",
                    pickLabel = "Choose PDF",
                    mimeFilters = arrayOf("application/pdf"),
                    showImageThumbs = false,
                    onPickSingleFile = onPickSingleFile,
                    onPickMultiFiles = onPickMultiFiles,
                    onRemoveFile = onRemoveFile,
                    trailingBadge = pdfCarousel?.let { "${it.totalPages} pages" }
                )
            }
            ToolInputType.MULTI_PDF -> {
                WorkbenchFileQueueCard(
                    title = if (def.id == "pdf_compare") "Two PDFs to Compare (File A & B)" else "PDF Files",
                    files = state.selectedFiles,
                    isMulti = true,
                    emptyHint = "Pick File A and File B PDFs to compare page-by-page",
                    pickLabel = "Select 2 PDFs",
                    mimeFilters = arrayOf("application/pdf"),
                    showImageThumbs = false,
                    onPickSingleFile = onPickSingleFile,
                    onPickMultiFiles = onPickMultiFiles,
                    onRemoveFile = onRemoveFile,
                    onMoveFile = onMoveFile
                )
            }
            ToolInputType.MULTI_IMAGE -> {
                WorkbenchFileQueueCard(
                    title = "Image Pages",
                    files = state.selectedFiles,
                    isMulti = true,
                    emptyHint = "Add images in order to assemble a crisp multi-page PDF",
                    pickLabel = "Select Images",
                    mimeFilters = arrayOf("image/*"),
                    showImageThumbs = true,
                    onPickSingleFile = onPickSingleFile,
                    onPickMultiFiles = onPickMultiFiles,
                    onRemoveFile = onRemoveFile,
                    onMoveFile = onMoveFile,
                    trailingBadge = if (state.selectedFiles.isNotEmpty()) "${state.selectedFiles.size} page(s)" else null
                )
            }
            ToolInputType.FILE -> {
                WorkbenchFileQueueCard(
                    title = "Word (.docx) File",
                    files = state.selectedFiles,
                    isMulti = false,
                    emptyHint = "Choose a .docx Word document to render as a paginated PDF",
                    pickLabel = "Choose DOCX",
                    mimeFilters = arrayOf("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "*/*"),
                    showImageThumbs = false,
                    onPickSingleFile = onPickSingleFile,
                    onPickMultiFiles = onPickMultiFiles,
                    onRemoveFile = onRemoveFile
                )
            }
            else -> Unit
        }

        // 2. Live PDF Page Carousel (for single-PDF tools)
        if (pdfCarousel != null && pdfCarousel.thumbs.isNotEmpty()) {
            val rotDeg = if (def.id == "pdf_rotate") (state.options["degrees"]?.toFloatOrNull() ?: 90f) else 0f
            val wmText = if (def.id == "pdf_watermark") state.options["text"] ?: "CONFIDENTIAL" else null
            val wmOpacity = if (def.id == "pdf_watermark") (state.options["opacity"]?.toFloatOrNull() ?: 0.25f) else 0.25f
            val numPreview = if (def.id == "pdf_page_numbers") {
                val startN = state.options["startNumber"]?.toIntOrNull()?.coerceAtLeast(1) ?: 1
                val totalN = startN + pdfCarousel.totalPages - 1
                when (state.options["format"] ?: "Page 1 of N") {
                    "1" -> "$startN"
                    "Page 1" -> "Page $startN"
                    "1 / N" -> "$startN / $totalN"
                    else -> "Page $startN of $totalN"
                }
            } else null

            PdfThumbnailCarouselCard(
                carousel = pdfCarousel,
                firstPageRotationDeg = rotDeg,
                watermarkPreviewText = wmText,
                watermarkOpacity = wmOpacity,
                pageNumberBadgePreview = numPreview,
                pageNumberPosition = state.options["position"]
            )
        }

        // 3. Tool-specific Interactive Controls
        when (def.id) {
            "pdf_rotate" -> {
                val deg = state.options["degrees"] ?: "90"
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Rotation Angle", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        listOf("90" to "90° CW", "180" to "180° Flip", "270" to "270° CCW").forEach { (valDeg, lbl) ->
                            val isSel = deg == valDeg
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOptionChanged("degrees", valDeg)
                                },
                                shape = ZeltonTheme.shapes.input,
                                color = if (isSel) HoneyYellow else colors.surfaceElevated,
                                border = BorderStroke(1.dp, if (isSel) DeepEspresso.copy(alpha = 0.4f) else colors.border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = ZeltonSpacing.md),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        Icons.Rounded.RotateRight,
                                        contentDescription = null,
                                        tint = if (isSel) DeepEspresso else colors.primaryAccent
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSel) DeepEspresso else colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            "pdf_compress" -> {
                val quality = (state.options["quality"]?.toFloatOrNull() ?: 65f).coerceIn(25f, 95f)
                val dpi = (state.options["dpi"]?.toFloatOrNull() ?: 120f).coerceIn(72f, 200f)
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Compression Profile", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf(
                            Triple("Email (Small)", "50", "96"),
                            Triple("Balanced", "65", "120"),
                            Triple("Crisp Print", "85", "168")
                        ).forEach { (lbl, q, d) ->
                            ZeltonCategoryChip(
                                label = lbl,
                                selected = quality.roundToInt().toString() == q && dpi.roundToInt().toString() == d,
                                onClick = {
                                    onOptionChanged("quality", q)
                                    onOptionChanged("dpi", d)
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    ZeltonSlider(
                        label = "JPEG Quality",
                        value = quality,
                        onValueChange = { onOptionChanged("quality", it.roundToInt().toString()) },
                        valueRange = 25f..95f,
                        step = 5f,
                        unit = "%"
                    )
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    ZeltonSlider(
                        label = "Render DPI",
                        value = dpi,
                        onValueChange = { onOptionChanged("dpi", it.roundToInt().toString()) },
                        valueRange = 72f..200f,
                        step = 12f,
                        unit = " dpi"
                    )
                }
            }

            "pdf_to_images" -> {
                val fmt = state.options["format"] ?: "PNG"
                val dpi = (state.options["dpi"]?.toFloatOrNull() ?: 144f).coerceIn(72f, 250f)
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Image Export Settings", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("PNG", "JPEG").forEach { f ->
                            ZeltonCategoryChip(label = f, selected = fmt == f, onClick = { onOptionChanged("format", f) })
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    ZeltonSlider(
                        label = "Resolution DPI",
                        value = dpi,
                        onValueChange = { onOptionChanged("dpi", it.roundToInt().toString()) },
                        valueRange = 72f..250f,
                        step = 12f,
                        unit = " dpi"
                    )
                }
            }

            "pdf_metadata" -> {
                val strip = state.options["strip"]?.toBooleanStrictOrNull() ?: false
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    WorkbenchSwitchRow(
                        title = "Export metadata-clean copy",
                        subtitle = "Clear title, author, subject, creator & producer tags",
                        checked = strip,
                        onToggle = { onOptionChanged("strip", it.toString()) }
                    )
                }
            }

            "pdf_watermark" -> {
                val wmText = state.options["text"] ?: "CONFIDENTIAL"
                val opacity = (state.options["opacity"]?.toFloatOrNull() ?: 0.25f).coerceIn(0.1f, 0.8f)
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Watermark Stamp", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    WorkbenchTextInputField(wmText, { onOptionChanged("text", it) }, "Watermark Text")
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    ZeltonSlider(
                        label = "Opacity",
                        value = opacity,
                        onValueChange = { onOptionChanged("opacity", String.format(Locale.US, "%.2f", it)) },
                        valueRange = 0.1f..0.8f,
                        step = 0.05f
                    )
                }
            }

            "pdf_page_numbers" -> {
                val pos = state.options["position"] ?: "Bottom Center"
                val fmt = state.options["format"] ?: "Page 1 of N"
                val startNum = state.options["startNumber"] ?: "1"
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Page Numbering", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Text("Position", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("Bottom Center", "Bottom Right", "Top Right").forEach { p ->
                            ZeltonCategoryChip(label = p, selected = pos == p, onClick = { onOptionChanged("position", p) })
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Text("Format", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm), verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("1", "Page 1", "1 / N", "Page 1 of N").forEach { f ->
                            ZeltonCategoryChip(label = f, selected = fmt == f, onClick = { onOptionChanged("format", f) })
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    WorkbenchTextInputField(startNum, { onOptionChanged("startNumber", it) }, "Starting Page #", keyboardType = KeyboardType.Number, mono = true)
                }
            }

            "pdf_protect", "pdf_unlock" -> {
                val isProtect = def.id == "pdf_protect"
                val password = state.options["password"] ?: "zelton123"
                var visible by remember(def.id) { mutableStateOf(false) }
                val strengthScore = remember(password) {
                    var s = 0
                    if (password.length >= 6) s++
                    if (password.length >= 10) s++
                    if (password.any { it.isDigit() } && password.any { it.isLetter() }) s++
                    if (password.any { !it.isLetterOrDigit() }) s++
                    s
                }
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isProtect) "AES-128 Encryption" else "Decryption Credentials", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Icon(
                            imageVector = if (isProtect) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = colors.primaryAccent
                        )
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { onOptionChanged("password", it) },
                        label = { Text(if (isProtect) "User Password (required)" else "Current PDF Password") },
                        singleLine = true,
                        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { visible = !visible }) {
                                Icon(
                                    imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (visible) "Hide password" else "Show password"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = ZeltonTheme.shapes.input,
                        colors = workbenchFieldColors()
                    )
                    if (isProtect) {
                        Spacer(Modifier.height(ZeltonSpacing.sm))
                        val (lbl, barColor) = when {
                            strengthScore >= 3 -> "Strong" to colors.success
                            strengthScore == 2 -> "Fair" to colors.warning
                            else -> "Weak" to colors.error
                        }
                        LinearProgressIndicator(
                            progress = { (strengthScore.coerceAtLeast(1) / 4f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = barColor,
                            trackColor = colors.borderSubtle
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("Password Strength: $lbl", style = MaterialTheme.typography.labelSmall, color = barColor)
                    }
                }
            }

            "pdf_text_search" -> {
                val query = state.options["query"] ?: "Zelton"
                val caseSensitive = state.options["caseSensitive"]?.toBooleanStrictOrNull() ?: false
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Search Query", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    WorkbenchTextInputField(query, { onOptionChanged("query", it) }, "Keyword or phrase")
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    WorkbenchSwitchRow("Case sensitive", checked = caseSensitive, onToggle = { onOptionChanged("caseSensitive", it.toString()) })
                }
            }

            "pdf_page_size" -> {
                val targetSize = state.options["targetSize"] ?: "A4"
                val specs = listOf(
                    Triple("A4", "210×297 mm", 210f / 297f),
                    Triple("Letter", "8.5×11 in", 8.5f / 11f),
                    Triple("Legal", "8.5×14 in", 8.5f / 14f),
                    Triple("A5", "148×210 mm", 148f / 210f)
                )
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Target Paper Standard", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        specs.forEach { (name, dimsLabel, ratio) ->
                            val isSel = targetSize == name
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOptionChanged("targetSize", name)
                                },
                                shape = ZeltonTheme.shapes.input,
                                color = if (isSel) HoneyYellow else colors.surfaceElevated,
                                border = BorderStroke(1.dp, if (isSel) DeepEspresso.copy(alpha = 0.4f) else colors.border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = ZeltonSpacing.sm, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .height(34.dp)
                                            .aspectRatio(ratio)
                                            .border(1.5.dp, if (isSel) DeepEspresso else colors.primaryAccent)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(name, style = MaterialTheme.typography.labelLarge, color = if (isSel) DeepEspresso else colors.textPrimary)
                                    Text(dimsLabel, style = MaterialTheme.typography.labelSmall, color = if (isSel) DeepEspresso else colors.textSecondary, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            "doc_docx_to_pdf" -> {
                val pageSize = state.options["pageSize"] ?: "A4 (595×842)"
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("PDF Page Size", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("A4 (595×842)", "US Letter (612×792)").forEach { ps ->
                            ZeltonCategoryChip(label = ps, selected = pageSize == ps, onClick = { onOptionChanged("pageSize", ps) })
                        }
                    }
                }
            }

            "doc_resume_builder" -> {
                val accent = state.options["accent"] ?: "Academic Navy"
                val parsedFields = remember(textFieldValue.text) {
                    val map = linkedMapOf<String, String>()
                    textFieldValue.text.lines().forEach { ln ->
                        val idx = ln.indexOf(':')
                        if (idx > 0) {
                            map[ln.substring(0, idx).trim()] = ln.substring(idx + 1).trim()
                        }
                    }
                    map
                }
                val updateField: (String, String) -> Unit = { fieldKey, newVal ->
                    val keysOrder = listOf("Name", "Title", "Contact", "Summary", "Education", "Skills", "Projects", "Experience")
                    val mutable = parsedFields.toMutableMap()
                    mutable[fieldKey] = newVal
                    val rebuilt = buildString {
                        keysOrder.forEach { k ->
                            val v = mutable[k].orEmpty()
                            if (v.isNotBlank()) appendLine("$k: $v")
                        }
                        mutable.forEach { (k, v) ->
                            if (k !in keysOrder && v.isNotBlank()) appendLine("$k: $v")
                        }
                    }.trimEnd()
                    onTextFieldValueChange(TextFieldValue(rebuilt))
                }
                val accentColor = when (accent) {
                    "Honey Amber" -> Color(0xFFB4690E)
                    "Classic Slate" -> Color(0xFF334155)
                    else -> Color(0xFF1E3A8A)
                }

                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Resume Builder Form", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        if (def.sampleInput != null) {
                            ZeltonTextButton(
                                text = "Fill Sample",
                                onClick = { onTextFieldValueChange(TextFieldValue(def.sampleInput.orEmpty())) }
                            )
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("Academic Navy", "Honey Amber", "Classic Slate").forEach { a ->
                            ZeltonCategoryChip(label = a, selected = accent == a, onClick = { onOptionChanged("accent", a) })
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        WorkbenchTextInputField(parsedFields["Name"].orEmpty(), { updateField("Name", it) }, "Full Name")
                        WorkbenchTextInputField(parsedFields["Title"].orEmpty(), { updateField("Title", it) }, "Headline / Title")
                        WorkbenchTextInputField(parsedFields["Contact"].orEmpty(), { updateField("Contact", it) }, "Contact (Email | Phone | City)")
                        WorkbenchTextInputField(parsedFields["Summary"].orEmpty(), { updateField("Summary", it) }, "Summary", singleLine = false, maxLines = 3)
                        WorkbenchTextInputField(parsedFields["Education"].orEmpty(), { updateField("Education", it) }, "Education", singleLine = false, maxLines = 2)
                        WorkbenchTextInputField(parsedFields["Skills"].orEmpty(), { updateField("Skills", it) }, "Skills")
                        WorkbenchTextInputField(parsedFields["Projects"].orEmpty(), { updateField("Projects", it) }, "Projects", singleLine = false, maxLines = 3)
                        WorkbenchTextInputField(parsedFields["Experience"].orEmpty(), { updateField("Experience", it) }, "Experience", singleLine = false, maxLines = 3)
                    }

                    if (parsedFields.isNotEmpty()) {
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        Text("Live Formatted Preview", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        Spacer(Modifier.height(ZeltonSpacing.xs))
                        Surface(
                            shape = ZeltonTheme.shapes.input,
                            color = Color.White,
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(ZeltonSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = parsedFields["Name"]?.ifBlank { "Your Name" } ?: "Your Name",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = accentColor
                                )
                                HorizontalDivider(thickness = 1.5.dp, color = accentColor)
                                parsedFields.filterKeys { it != "Name" }.forEach { (k, v) ->
                                    if (v.isNotBlank()) {
                                        Text(k.uppercase(Locale.ROOT), fontWeight = FontWeight.Bold, fontSize = 11.sp, color = accentColor)
                                        Text(v, fontSize = 12.sp, color = Color(0xFF1E293B))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "doc_cover_letter" -> {
                val applicant = state.options["applicant"] ?: "Aarav Kulkarni"
                val role = state.options["role"] ?: "Android Engineering Intern"
                val company = state.options["company"] ?: "HoneyLab Systems"
                val highlights = state.options["highlights"] ?: "Kotlin, Jetpack Compose, and building local-first mobile apps"
                val tone = state.options["tone"] ?: "Professional"

                val opener = when (tone) {
                    "Enthusiastic" -> "I am excited to apply for the $role position at $company!"
                    "Academic / Research" -> "I am writing to express my strong interest in the $role opportunity at $company."
                    else -> "Please accept this letter as my application for the $role position at $company."
                }
                val liveLetter = """
                    Dear Hiring Manager at ${company.ifBlank { "your organization" }},

                    $opener With hands-on experience in $highlights, I am confident in my ability to contribute meaningfully to your team from day one.

                    In my recent projects, I have focused on writing clean, reliable, and well-tested solutions while collaborating effectively under tight deadlines. I particularly value ${company.ifBlank { "your organization" }}'s commitment to engineering quality and user-focused design, and I welcome the opportunity to bring that same rigor to the ${role.ifBlank { "Engineering" }} role.

                    Thank you for considering my application. I look forward to discussing how my background aligns with your team's goals.

                    Sincerely,
                    ${applicant.ifBlank { "Applicant" }}
                """.trimIndent()

                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Cover Letter Fields", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("Professional", "Enthusiastic", "Academic / Research").forEach { t ->
                            ZeltonCategoryChip(label = t, selected = tone == t, onClick = { onOptionChanged("tone", t) })
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        WorkbenchTextInputField(applicant, { onOptionChanged("applicant", it) }, "Your Name")
                        WorkbenchTextInputField(role, { onOptionChanged("role", it) }, "Target Role")
                        WorkbenchTextInputField(company, { onOptionChanged("company", it) }, "Company / Organization")
                        WorkbenchTextInputField(highlights, { onOptionChanged("highlights", it) }, "Key Skills & Achievement", singleLine = false, maxLines = 3)
                    }
                }

                ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Live Cover Letter", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        IconButton(onClick = { onCopyText(liveLetter) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy letter", tint = colors.primaryAccent)
                        }
                    }
                    Text(liveLetter, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                }
            }

            "doc_citation_gen" -> {
                val style = state.options["style"] ?: "APA 7"
                val sourceType = state.options["sourceType"] ?: "Journal Article"
                val author = state.options["author"] ?: "Knuth, Donald E."
                val title = state.options["title"] ?: "Structured Programming with go to Statements"
                val container = state.options["container"] ?: "ACM Computing Surveys"
                val year = state.options["year"] ?: "1974"
                val extra = state.options["urlOrPages"] ?: "Vol. 6(4), pp. 261-301"

                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Citation Style & Source", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm), verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("APA 7", "MLA 9", "Chicago 17", "IEEE", "Harvard", "All Styles").forEach { s ->
                            ZeltonCategoryChip(label = s, selected = style == s, onClick = { onOptionChanged("style", s) })
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("Journal Article", "Book", "Website").forEach { st ->
                            ZeltonCategoryChip(label = st, selected = sourceType == st, onClick = { onOptionChanged("sourceType", st) })
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        WorkbenchTextInputField(author, { onOptionChanged("author", it) }, "Author (Last, First)")
                        WorkbenchTextInputField(title, { onOptionChanged("title", it) }, "Title")
                        WorkbenchTextInputField(container, { onOptionChanged("container", it) }, "Journal / Publisher / Site")
                        Row(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                            WorkbenchTextInputField(year, { onOptionChanged("year", it) }, "Year", keyboardType = KeyboardType.Number, mono = true, modifier = Modifier.weight(0.35f))
                            WorkbenchTextInputField(extra, { onOptionChanged("urlOrPages", it) }, "Pages / Vol / URL", modifier = Modifier.weight(0.65f))
                        }
                    }
                }

                val stylesToShow = if (style == "All Styles") listOf("APA 7", "MLA 9", "Chicago 17", "IEEE", "Harvard") else listOf(style)
                ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                    Text("Formatted Citation(s)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        stylesToShow.forEach { st ->
                            val formatted = formatDocCitation(st, sourceType, author, title, container, year, extra)
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCopyText(formatted)
                                },
                                shape = ZeltonTheme.shapes.input,
                                color = colors.backgroundSecondary,
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(ZeltonSpacing.md),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(st, style = MaterialTheme.typography.labelLarge, color = colors.primaryAccent)
                                        Spacer(Modifier.height(2.dp))
                                        Text(formatted, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                    }
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $st", tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            "doc_bibliography_gen" -> {
                val style = state.options["style"] ?: "APA 7"
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Bibliography Style", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        if (def.sampleInput != null) {
                            ZeltonTextButton(
                                text = "Sample",
                                onClick = { onTextFieldValueChange(TextFieldValue(def.sampleInput.orEmpty())) }
                            )
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm), verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("APA 7", "MLA 9", "Chicago 17", "IEEE", "Harvard", "BibTeX").forEach { s ->
                            ZeltonCategoryChip(label = s, selected = style == s, onClick = { onOptionChanged("style", s) })
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    OutlinedTextField(
                        value = textFieldValue,
                        onValueChange = onTextFieldValueChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        label = { Text("Author | Title | Journal/Publisher | Year | Pages/URL") },
                        textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                        shape = ZeltonTheme.shapes.input,
                        colors = workbenchFieldColors()
                    )
                }

                val parsedEntries = remember(textFieldValue.text, style) {
                    val lines = textFieldValue.text.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    lines.mapNotNull { ln ->
                        val p = ln.split('|').map { it.trim() }
                        if (p.size < 3) null else {
                            p[0] to formatDocCitation(style, "Journal Article", p[0], p[1], p[2], p.getOrElse(3) { "n.d." }, p.getOrElse(4) { "" })
                        }
                    }.let { list ->
                        if (style == "IEEE") list.mapIndexed { i, (_, e) -> "[${i + 1}] $e" }
                        else list.sortedBy { it.first.lowercase(Locale.ROOT) }.map { it.second }
                    }
                }
                if (parsedEntries.isNotEmpty()) {
                    ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Sorted References (${parsedEntries.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            IconButton(onClick = { onCopyText(parsedEntries.joinToString("\n\n")) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy all", tint = colors.primaryAccent)
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                            parsedEntries.forEach { entry ->
                                Surface(
                                    onClick = { onCopyText(entry) },
                                    shape = ZeltonTheme.shapes.input,
                                    color = colors.backgroundSecondary,
                                    border = BorderStroke(1.dp, colors.border)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(ZeltonSpacing.sm),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(entry, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                        Spacer(Modifier.width(ZeltonSpacing.xs))
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Primary Action CTA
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
            leadingIcon = if (def.category.id == "pdf") Icons.Rounded.PictureAsPdf else Icons.Rounded.Description,
            modifier = Modifier.fillMaxWidth()
        )

        if (state.isRunning) {
            ZeltonLoadingState(
                title = "Processing ${def.name}…",
                subtitle = state.progressMessage.ifBlank { "Working locally on-device" },
                progress = state.progress
            )
        }

        // 5. Specialized Result Cards
        when (val res = state.result) {
            is ToolExecutionResult.Error -> ZeltonErrorBanner(message = res.message, line = res.line, column = res.column)
            is ToolExecutionResult.TextOutput -> {
                when (def.id) {
                    "pdf_text_search" -> {
                        val query = state.options["query"].orEmpty().trim()
                        val caseSensitive = state.options["caseSensitive"]?.toBooleanStrictOrNull() ?: false
                        val lines = res.text.lines()
                        val hitLines = lines.filter { it.startsWith("Page ") }
                        if (res.stats.isNotEmpty()) StatSummaryStrip(stats = res.stats)
                        ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Search Matches (${hitLines.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Row {
                                    IconButton(onClick = { onCopyText(res.text) }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent)
                                    }
                                    IconButton(onClick = { onExportText(res) }) {
                                        Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary)
                                    }
                                }
                            }
                            if (hitLines.isEmpty()) {
                                Text(res.text, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                                    hitLines.forEach { ln ->
                                        val colon = ln.indexOf(':')
                                        val pageBadge = if (colon > 0) ln.substring(0, colon) else "Match"
                                        val body = if (colon > 0) ln.substring(colon + 1).trim() else ln
                                        val highlighted = remember(body, query, caseSensitive) {
                                            buildAnnotatedString {
                                                if (query.isBlank()) {
                                                    append(body)
                                                } else {
                                                    var cursor = 0
                                                    while (cursor < body.length) {
                                                        val idx = body.indexOf(query, cursor, ignoreCase = !caseSensitive)
                                                        if (idx < 0) {
                                                            append(body.substring(cursor))
                                                            break
                                                        }
                                                        if (idx > cursor) append(body.substring(cursor, idx))
                                                        withStyle(SpanStyle(background = HoneyYellow, color = DeepEspresso, fontWeight = FontWeight.Bold)) {
                                                            append(body.substring(idx, idx + query.length))
                                                        }
                                                        cursor = idx + query.length
                                                    }
                                                }
                                            }
                                        }
                                        Surface(
                                            shape = ZeltonTheme.shapes.input,
                                            color = colors.surfaceElevated,
                                            border = BorderStroke(1.dp, colors.borderSubtle)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(ZeltonSpacing.sm),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Surface(shape = RoundedCornerShape(50), color = HoneyYellow) {
                                                    Text(
                                                        text = pageBadge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = DeepEspresso,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Spacer(Modifier.width(ZeltonSpacing.sm))
                                                Text(highlighted, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "pdf_compare" -> {
                        if (res.stats.isNotEmpty()) StatSummaryStrip(stats = res.stats)
                        val blocks = remember(res.text) {
                            val list = mutableListOf<Pair<String, List<String>>>()
                            var curTitle: String? = null
                            var curDetails = mutableListOf<String>()
                            res.text.lines().forEach { ln ->
                                if (ln.startsWith("Page ")) {
                                    curTitle?.let { list.add(it to curDetails.toList()) }
                                    curTitle = ln
                                    curDetails = mutableListOf()
                                } else if (curTitle != null && ln.isNotBlank()) {
                                    curDetails.add(ln)
                                }
                            }
                            curTitle?.let { list.add(it to curDetails.toList()) }
                            list
                        }
                        ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Page-by-Page Diff", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Row {
                                    IconButton(onClick = { onCopyText(res.text) }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent)
                                    }
                                    IconButton(onClick = { onExportText(res) }) {
                                        Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary)
                                    }
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                                blocks.forEach { (header, details) ->
                                    val isChanged = header.contains("CHANGED") || header.contains("ADDED") || header.contains("REMOVED")
                                    Surface(
                                        shape = ZeltonTheme.shapes.input,
                                        color = colors.surfaceElevated,
                                        border = BorderStroke(1.dp, if (isChanged) colors.warning else colors.success.copy(alpha = 0.5f))
                                    ) {
                                        Column(modifier = Modifier.padding(ZeltonSpacing.sm)) {
                                            Text(
                                                text = header,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isChanged) colors.warning else colors.success
                                            )
                                            details.forEach { d ->
                                                val t = d.trim()
                                                val lineColor = when {
                                                    t.startsWith("+") -> colors.success
                                                    t.startsWith("-") -> colors.error
                                                    else -> colors.textSecondary
                                                }
                                                Text(t, style = ZeltonMonoStyle, color = lineColor)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "pdf_metadata", "pdf_page_count" -> {
                        if (res.stats.isNotEmpty()) StatSummaryStrip(stats = res.stats)
                        val rows = remember(res.text) {
                            res.text.lines().mapNotNull { ln ->
                                val idx = ln.indexOf(':')
                                if (idx > 0) ln.substring(0, idx).trim() to ln.substring(idx + 1).trim() else null
                            }
                        }
                        ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Structured Report", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Row {
                                    IconButton(onClick = { onCopyText(res.text) }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent)
                                    }
                                    IconButton(onClick = { onExportText(res) }) {
                                        Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary)
                                    }
                                    IconButton(onClick = { onShareText(res) }) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textSecondary)
                                    }
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                                rows.forEach { (k, v) ->
                                    Surface(shape = ZeltonTheme.shapes.small, color = colors.surfaceElevated) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = ZeltonSpacing.sm, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(k, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                            Text(v, style = ZeltonMonoStyle, color = colors.primaryAccent)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> WorkbenchTextResultCard(
                        title = "Extracted Output",
                        result = res,
                        onCopyText = onCopyText,
                        onExportText = onExportText,
                        onShareText = onShareText
                    )
                }
            }
            is ToolExecutionResult.FileOutput -> {
                if (def.id == "pdf_compress" && selected != null && selected.sizeBytes > 0L && res.files.isNotEmpty()) {
                    val outBytes = res.files.first().sizeBytes
                    val savedBytes = (selected.sizeBytes - outBytes).coerceAtLeast(0L)
                    val savedPct = ((selected.sizeBytes - outBytes) * 100f / selected.sizeBytes).coerceIn(-100f, 100f)
                    val ratio = (outBytes.toFloat() / selected.sizeBytes).coerceIn(0.05f, 1f)
                    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Byte Savings Meter", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Spacer(Modifier.height(ZeltonSpacing.xs))
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier.fillMaxWidth(),
                            color = if (savedPct > 0f) colors.success else colors.warning,
                            trackColor = colors.borderSubtle
                        )
                        Spacer(Modifier.height(ZeltonSpacing.xs))
                        Text(
                            text = "${SafFileHelper.formatBytes(selected.sizeBytes)} → ${SafFileHelper.formatBytes(outBytes)} (${if (savedPct >= 0) "${savedPct.roundToInt()}% saved (${SafFileHelper.formatBytes(savedBytes)})" else "No reduction"})",
                            style = ZeltonMonoStyle,
                            color = if (savedPct > 0f) colors.success else colors.textSecondary
                        )
                    }
                }
                WorkbenchStandardFileResult(
                    def = def,
                    result = res,
                    onSaveFile = onSaveFile,
                    onShareFile = onShareFile,
                    onViewFile = onViewFile,
                    onSaveAllToNewFolder = onSaveAllToNewFolder,
                    onDownloadAllAsZip = onDownloadAllAsZip,
                    gridImages = def.id == "pdf_to_images"
                )
            }
            null -> Unit
        }
    }
}

// ============================================================================
// 3. MEDIA AUDIO & VIDEO STUDIO (8 Audio + 8 Video -> specialUiKey = "media_studio_pro")
// ============================================================================

private data class ProAudioSummary(
    val durationMs: Long,
    val bitrateKbps: Int?,
    val sampleRateHz: Int?,
    val mime: String?,
    val title: String?,
    val artist: String?,
    val album: String?,
    val bars: List<Float>
)

private data class ProVideoSummary(
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val bitrateKbps: Int?,
    val rotation: Int,
    val hasAudio: String,
    val mime: String?,
    val frames: List<Bitmap>
)

@Composable
private fun rememberProAudioSummary(uriString: String?): ProAudioSummary? {
    val context = LocalContext.current
    return produceState<ProAudioSummary?>(initialValue = null, uriString) {
        if (uriString.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            val mmr = MediaMetadataRetriever()
            var durationMs = 0L
            var bitrateKbps: Int? = null
            var sampleRateHz: Int? = null
            var mime: String? = null
            var title: String? = null
            var artist: String? = null
            var album: String? = null
            runCatching {
                mmr.setDataSource(context, Uri.parse(uriString))
                durationMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                bitrateKbps = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull()?.div(1000)?.toInt()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    sampleRateHz = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull()
                }
                mime = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                title = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                artist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                album = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            }
            runCatching { mmr.release() }

            val extractor = MediaExtractor()
            var codec: MediaCodec? = null
            val bars = try {
                extractor.setDataSource(context, Uri.parse(uriString), null)
                var trackIdx = -1
                var format: MediaFormat? = null
                for (i in 0 until extractor.trackCount) {
                    val fmt = extractor.getTrackFormat(i)
                    val trackMime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                    if (trackMime.startsWith("audio/")) {
                        trackIdx = i
                        format = fmt
                        break
                    }
                }
                if (trackIdx < 0 || format == null) {
                    List(44) { 0.35f }
                } else {
                    if (sampleRateHz == null && format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        sampleRateHz = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    }
                    extractor.selectTrack(trackIdx)
                    val m = format.getString(MediaFormat.KEY_MIME)!!
                    codec = MediaCodec.createDecoderByType(m).apply {
                        configure(format, null, null, 0)
                        start()
                    }
                    val info = MediaCodec.BufferInfo()
                    val amps = ArrayList<Int>(4096)
                    var inEos = false
                    var outEos = false
                    var iter = 0
                    while (!outEos && iter < 250 && amps.size < 160_000) {
                        iter++
                        if (!inEos) {
                            val inIdx = codec.dequeueInputBuffer(4000)
                            if (inIdx >= 0) {
                                val buf = codec.getInputBuffer(inIdx)!!
                                val sz = extractor.readSampleData(buf, 0)
                                if (sz < 0) {
                                    codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    inEos = true
                                } else {
                                    codec.queueInputBuffer(inIdx, 0, sz, extractor.sampleTime, 0)
                                    extractor.advance()
                                }
                            }
                        }
                        val outIdx = codec.dequeueOutputBuffer(info, 4000)
                        if (outIdx >= 0) {
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outEos = true
                            val outBuf = codec.getOutputBuffer(outIdx)
                            if (outBuf != null && info.size > 0) {
                                outBuf.position(info.offset)
                                outBuf.limit(info.offset + info.size)
                                val slice = ByteArray(info.size)
                                outBuf.get(slice)
                                val sb = ByteBuffer.wrap(slice).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                                var i = 0
                                while (i < sb.limit()) {
                                    amps.add(abs(sb.get(i).toInt()))
                                    i += 32
                                }
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                        }
                    }
                    if (amps.isEmpty()) List(44) { 0.35f } else {
                        val barCount = 44
                        val step = (amps.size / barCount).coerceAtLeast(1)
                        val peaks = (0 until barCount).map { b ->
                            var mx = 0
                            val st = b * step
                            val en = ((b + 1) * step).coerceAtMost(amps.size)
                            for (k in st until en) if (amps[k] > mx) mx = amps[k]
                            mx
                        }
                        val maxP = peaks.maxOrNull()?.coerceAtLeast(1) ?: 1
                        peaks.map { (it.toFloat() / maxP).coerceIn(0.12f, 1f) }
                    }
                }
            } catch (_: Throwable) {
                List(44) { 0.35f }
            } finally {
                runCatching { codec?.stop() }
                runCatching { codec?.release() }
                runCatching { extractor.release() }
            }

            ProAudioSummary(durationMs, bitrateKbps, sampleRateHz, mime, title, artist, album, bars)
        }
    }.value
}

@Composable
private fun rememberProVideoSummary(uriString: String?): ProVideoSummary? {
    val context = LocalContext.current
    return produceState<ProVideoSummary?>(initialValue = null, uriString) {
        if (uriString.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(context, Uri.parse(uriString))
                val durMs = (mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 3000L).coerceAtLeast(200L)
                val w = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                val h = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                val bitrate = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull()?.div(1000)?.toInt()
                val rot = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                val hasAudio = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) ?: "-"
                val mime = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                val frames = (0 until 6).mapNotNull { idx ->
                    val us = ((durMs * (idx + 0.5)) / 6.0 * 1000.0).toLong()
                    mmr.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { raw ->
                        val maxSide = max(raw.width, raw.height).coerceAtLeast(1)
                        if (maxSide > 180) {
                            val r = 180f / maxSide
                            val s = Bitmap.createScaledBitmap(raw, (raw.width * r).toInt().coerceAtLeast(1), (raw.height * r).toInt().coerceAtLeast(1), true)
                            if (s !== raw && !raw.isRecycled) raw.recycle()
                            s
                        } else raw
                    }
                }
                ProVideoSummary(durMs, w, h, bitrate, rot, hasAudio, mime, frames)
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { mmr.release() }
            }
        }
    }.value
}

@Composable
private fun SpecTableCard(title: String, rows: List<Pair<String, String>>) {
    val colors = ZeltonTheme.colors
    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        Spacer(Modifier.height(ZeltonSpacing.sm))
        Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
            rows.forEach { (k, v) ->
                Surface(shape = ZeltonTheme.shapes.small, color = colors.surfaceElevated) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ZeltonSpacing.sm, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(k, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        Text(v, style = ZeltonMonoStyle, color = colors.primaryAccent)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MediaAudioVideoStudioPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onPickSingleFile: (Array<String>) -> Unit,
    onPickMultiFiles: (Array<String>) -> Unit,
    onRemoveFile: (String) -> Unit,
    onMoveFile: (Int, Int) -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onCopyText: (String) -> Unit,
    onExportText: (ToolExecutionResult.TextOutput) -> Unit,
    onShareText: (ToolExecutionResult.TextOutput) -> Unit,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit,
    onSaveAllToNewFolder: (List<GeneratedFile>, String) -> Unit,
    onDownloadAllAsZip: (List<GeneratedFile>, String) -> Unit
) {
    val colors = ZeltonTheme.colors
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val selected = state.selectedFiles.firstOrNull()

    val isAudio = def.inputType == ToolInputType.AUDIO
    val isGifInput = def.id == "gif_frames"
    val audioSummary = if (isAudio) rememberProAudioSummary(selected?.uriString) else null
    val videoSummary = if (!isAudio && !isGifInput) rememberProVideoSummary(selected?.uriString) else null

    var previewPlaying by remember(selected?.uriString) { mutableStateOf(false) }
    val playerHolder = remember(selected?.uriString) {
        object { var player: MediaPlayer? = null }
    }
    DisposableEffect(selected?.uriString) {
        onDispose {
            runCatching { playerHolder.player?.stop() }
            runCatching { playerHolder.player?.release() }
            playerHolder.player = null
            previewPlaying = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        // 1. Source Picker
        val mimeFilters = when {
            isAudio -> arrayOf("audio/*", "application/ogg")
            isGifInput -> arrayOf("image/gif")
            else -> arrayOf("video/*")
        }
        WorkbenchFileQueueCard(
            title = when {
                isAudio -> "Source Audio Track"
                isGifInput -> "Source Animated GIF"
                else -> "Source Video Clip"
            },
            files = state.selectedFiles,
            isMulti = false,
            emptyHint = when {
                isAudio -> "Choose an MP3, M4A, WAV, OGG or FLAC file to inspect waveform & process locally"
                isGifInput -> "Choose an animated .gif file to extract every individual PNG frame"
                else -> "Choose an MP4, MOV, MKV or WebM clip to inspect filmstrip & process locally"
            },
            pickLabel = when {
                isAudio -> "Choose Audio"
                isGifInput -> "Choose GIF"
                else -> "Choose Video"
            },
            mimeFilters = mimeFilters,
            showImageThumbs = isGifInput,
            onPickSingleFile = onPickSingleFile,
            onPickMultiFiles = onPickMultiFiles,
            onRemoveFile = onRemoveFile,
            trailingBadge = when {
                audioSummary != null && audioSummary.durationMs > 0L -> formatDurationShort(audioSummary.durationMs)
                videoSummary != null && videoSummary.durationMs > 0L -> "${videoSummary.width}×${videoSummary.height} · ${formatDurationShort(videoSummary.durationMs)}"
                else -> null
            }
        )

        // 2. Waveform / Video Filmstrip Preview Header
        if (selected != null && isAudio && audioSummary != null) {
            ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = colors.primaryAccent)
                        Text("Source Waveform", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    IconButton(onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (previewPlaying) {
                            runCatching { playerHolder.player?.pause() }
                            previewPlaying = false
                        } else {
                            runCatching {
                                val mp = playerHolder.player ?: MediaPlayer().apply {
                                    setDataSource(context, Uri.parse(selected.uriString))
                                    prepare()
                                    setOnCompletionListener { previewPlaying = false }
                                }.also { playerHolder.player = it }
                                mp.start()
                                previewPlaying = true
                            }.onFailure { previewPlaying = false }
                        }
                    }) {
                        Icon(
                            imageVector = if (previewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (previewPlaying) "Pause" else "Play",
                            tint = colors.primaryAccent
                        )
                    }
                }
                Spacer(Modifier.height(ZeltonSpacing.xs))
                val accent = colors.primaryAccent
                Surface(
                    shape = ZeltonTheme.shapes.input,
                    color = colors.backgroundSecondary,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .padding(ZeltonSpacing.sm)
                    ) {
                        val bars = audioSummary.bars
                        val bw = size.width / (bars.size * 1.6f)
                        val gap = bw * 0.6f
                        bars.forEachIndexed { i, amp ->
                            val bh = (amp * size.height).coerceAtLeast(4f)
                            drawRect(
                                color = accent,
                                topLeft = Offset(i * (bw + gap), (size.height - bh) / 2f),
                                size = Size(bw, bh)
                            )
                        }
                    }
                }
            }
        } else if (selected != null && !isAudio && !isGifInput && videoSummary != null && videoSummary.frames.isNotEmpty()) {
            ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        Icon(Icons.Rounded.Movie, contentDescription = null, tint = colors.primaryAccent)
                        Text("Video Filmstrip", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Text("${videoSummary.width}×${videoSummary.height}", style = ZeltonMonoStyle, color = colors.primaryAccent)
                }
                Spacer(Modifier.height(ZeltonSpacing.sm))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ZeltonTheme.shapes.input)
                        .background(colors.backgroundSecondary)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    videoSummary.frames.forEachIndexed { idx, bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Frame ${idx + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                        )
                    }
                }
            }
        } else if (selected != null && isGifInput) {
            ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                Text("Source GIF Preview", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                Spacer(Modifier.height(ZeltonSpacing.sm))
                AsyncImage(
                    model = Uri.parse(selected.uriString),
                    contentDescription = selected.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(ZeltonTheme.shapes.input)
                        .background(colors.backgroundSecondary)
                )
            }
        }

        // 3. Tool-specific Preset Controls
        when (def.id) {
            "audio_convert", "audio_voice_export" -> {
                val choices = if (def.id == "audio_convert") listOf("WAV (PCM)", "M4A (AAC)") else listOf("M4A (AAC)", "WAV (16-bit PCM)")
                val current = state.options["format"] ?: choices.first()
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Target Audio Format", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        choices.forEach { c ->
                            ZeltonCategoryChip(label = c, selected = current == c, onClick = { onOptionChanged("format", c) })
                        }
                    }
                }
            }

            "audio_metadata" -> {
                if (audioSummary != null) {
                    SpecTableCard(
                        title = "Audio Stream Specifications",
                        rows = listOf(
                            "Duration" to String.format(Locale.US, "%.2f s", audioSummary.durationMs / 1000.0),
                            "MIME Type" to (audioSummary.mime ?: "-"),
                            "Bitrate" to (audioSummary.bitrateKbps?.let { "$it kbps" } ?: "-"),
                            "Sample Rate" to (audioSummary.sampleRateHz?.let { "$it Hz" } ?: "-"),
                            "Title" to (audioSummary.title ?: "-"),
                            "Artist" to (audioSummary.artist ?: "-"),
                            "Album" to (audioSummary.album ?: "-")
                        )
                    )
                }
            }

            "audio_speed" -> {
                val speed = (state.options["speed"]?.toFloatOrNull() ?: 1.2f).coerceIn(0.5f, 2.0f)
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = colors.primaryAccent)
                        Text("Playback Speed", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm), verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("0.5", "0.8", "1.0", "1.2", "1.5", "2.0").forEach { sp ->
                            ZeltonCategoryChip(
                                label = "${sp}×",
                                selected = String.format(Locale.US, "%.1f", speed) == sp,
                                onClick = { onOptionChanged("speed", sp) }
                            )
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    ZeltonSlider(
                        label = "Speed Multiplier",
                        value = speed,
                        onValueChange = { onOptionChanged("speed", String.format(Locale.US, "%.1f", it)) },
                        valueRange = 0.5f..2.0f,
                        step = 0.1f,
                        unit = "×"
                    )
                }
            }

            "audio_volume" -> {
                val gain = (state.options["gainPct"]?.toFloatOrNull() ?: 150f).coerceIn(25f, 300f)
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = colors.primaryAccent)
                        Text("Volume Gain", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("50", "100", "150", "200", "250").forEach { g ->
                            ZeltonCategoryChip(label = "$g%", selected = gain.roundToInt().toString() == g, onClick = { onOptionChanged("gainPct", g) })
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    ZeltonSlider(
                        label = "Gain",
                        value = gain,
                        onValueChange = { onOptionChanged("gainPct", it.roundToInt().toString()) },
                        valueRange = 25f..300f,
                        step = 25f,
                        unit = "%"
                    )
                }
            }

            "audio_fade" -> {
                val fadeIn = (state.options["fadeInSec"]?.toFloatOrNull() ?: 2f).coerceIn(0f, 10f)
                val fadeOut = (state.options["fadeOutSec"]?.toFloatOrNull() ?: 2f).coerceIn(0f, 10f)
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Fade Envelopes", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("Quick (0.5s)" to "0.5", "Smooth (2s)" to "2.0", "Long (5s)" to "5.0").forEach { (lbl, sec) ->
                            ZeltonCategoryChip(
                                label = lbl,
                                selected = String.format(Locale.US, "%.1f", fadeIn) == sec && String.format(Locale.US, "%.1f", fadeOut) == sec,
                                onClick = {
                                    onOptionChanged("fadeInSec", sec)
                                    onOptionChanged("fadeOutSec", sec)
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    ZeltonSlider(
                        label = "Fade In",
                        value = fadeIn,
                        onValueChange = { onOptionChanged("fadeInSec", String.format(Locale.US, "%.1f", it)) },
                        valueRange = 0f..10f,
                        step = 0.5f,
                        unit = " s"
                    )
                    ZeltonSlider(
                        label = "Fade Out",
                        value = fadeOut,
                        onValueChange = { onOptionChanged("fadeOutSec", String.format(Locale.US, "%.1f", it)) },
                        valueRange = 0f..10f,
                        step = 0.5f,
                        unit = " s"
                    )
                }
            }

            "audio_silence_remover" -> {
                val thresh = (state.options["thresholdDb"]?.toFloatOrNull() ?: -35f).coerceIn(-60f, -15f)
                val span = (state.options["minSilenceMs"]?.toFloatOrNull() ?: 400f).coerceIn(200f, 2000f)
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Silence Detection", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("Quiet Room (-45 dB)" to "-45", "Lecture (-35 dB)" to "-35", "Aggressive (-25 dB)" to "-25").forEach { (lbl, db) ->
                            ZeltonCategoryChip(label = lbl, selected = thresh.roundToInt().toString() == db, onClick = { onOptionChanged("thresholdDb", db) })
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    ZeltonSlider(
                        label = "Silence Threshold",
                        value = thresh,
                        onValueChange = { onOptionChanged("thresholdDb", it.roundToInt().toString()) },
                        valueRange = -60f..-15f,
                        step = 5f,
                        unit = " dB"
                    )
                    ZeltonSlider(
                        label = "Min Silence Span",
                        value = span,
                        onValueChange = { onOptionChanged("minSilenceMs", it.roundToInt().toString()) },
                        valueRange = 200f..2000f,
                        step = 100f,
                        unit = " ms"
                    )
                }
            }

            "video_compress" -> {
                val height = state.options["height"] ?: "720p"
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        Icon(Icons.Rounded.Compress, contentDescription = null, tint = colors.primaryAccent)
                        Text("Target Resolution", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("480p", "720p", "1080p").forEach { res ->
                            ZeltonCategoryChip(label = res, selected = height == res, onClick = { onOptionChanged("height", res) })
                        }
                    }
                }
            }

            "video_convert" -> {
                val codec = state.options["codec"] ?: "H.264 (Compatible)"
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Target MP4 Codec", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("H.264 (Compatible)", "H.265 (HEVC)").forEach { c ->
                            ZeltonCategoryChip(label = c, selected = codec == c, onClick = { onOptionChanged("codec", c) })
                        }
                    }
                }
            }

            "video_metadata" -> {
                if (videoSummary != null) {
                    SpecTableCard(
                        title = "Video Stream Specifications",
                        rows = listOf(
                            "Resolution" to "${videoSummary.width}×${videoSummary.height}",
                            "Duration" to String.format(Locale.US, "%.2f s", videoSummary.durationMs / 1000.0),
                            "MIME Type" to (videoSummary.mime ?: "-"),
                            "Bitrate" to (videoSummary.bitrateKbps?.let { "$it kbps" } ?: "-"),
                            "Rotation" to "${videoSummary.rotation}°",
                            "Has Audio" to videoSummary.hasAudio
                        )
                    )
                }
            }

            "video_thumbnail" -> {
                val count = (state.options["count"]?.toFloatOrNull() ?: 4f).coerceIn(1f, 8f)
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Thumbnails to Extract", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf(1, 2, 4, 6, 8).forEach { n ->
                            ZeltonCategoryChip(label = "$n Frame(s)", selected = count.roundToInt() == n, onClick = { onOptionChanged("count", n.toString()) })
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    ZeltonSlider(
                        label = "Frames",
                        value = count,
                        onValueChange = { onOptionChanged("count", it.roundToInt().toString()) },
                        valueRange = 1f..8f,
                        step = 1f
                    )
                }
            }

            "video_subtitle_extractor" -> {
                val fmt = state.options["format"] ?: "SRT"
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = colors.primaryAccent)
                        Text("Subtitle Export Format", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("SRT", "WebVTT").forEach { f ->
                            ZeltonCategoryChip(label = f, selected = fmt == f, onClick = { onOptionChanged("format", f) })
                        }
                    }
                }
            }

            "video_frame_capture" -> {
                val timestamps = state.options["timestamps"] ?: "0.2, 0.8"
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Capture Timestamps", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    if (videoSummary != null && videoSummary.durationMs > 0L) {
                        val durSec = videoSummary.durationMs / 1000.0
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                            ZeltonCategoryChip(
                                label = "Start / Mid / End",
                                selected = false,
                                onClick = {
                                    val mid = String.format(Locale.US, "%.1f", durSec * 0.5)
                                    val end = String.format(Locale.US, "%.1f", (durSec - 0.2).coerceAtLeast(0.1))
                                    onOptionChanged("timestamps", "0.1, $mid, $end")
                                }
                            )
                            ZeltonCategoryChip(
                                label = "5 Even Stills",
                                selected = false,
                                onClick = {
                                    val pts = (1..5).joinToString(", ") { idx ->
                                        String.format(Locale.US, "%.1f", durSec * idx / 6.0)
                                    }
                                    onOptionChanged("timestamps", pts)
                                }
                            )
                        }
                        Spacer(Modifier.height(ZeltonSpacing.sm))
                    }
                    WorkbenchTextInputField(
                        value = timestamps,
                        onValueChange = { onOptionChanged("timestamps", it) },
                        label = "Timestamps in seconds (comma-separated)",
                        placeholder = "0.2, 0.8, 1.5",
                        mono = true
                    )
                }
            }

            "video_aspect_ratio" -> {
                val ratio = state.options["ratio"] ?: "9:16 Vertical (Shorts/Reels)"
                val layout = state.options["layout"] ?: "Fit (Letterbox)"
                val targetAspect = when {
                    ratio.startsWith("16:9") -> 16f / 9f
                    ratio.startsWith("1:1") -> 1f
                    ratio.startsWith("4:5") -> 4f / 5f
                    else -> 9f / 16f
                }
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Aspect Ratio & Framing", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm), verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("9:16 Vertical (Shorts/Reels)", "16:9 Landscape", "1:1 Square", "4:5 Portrait").forEach { r ->
                            ZeltonCategoryChip(label = r.substringBefore(" ("), selected = ratio == r, onClick = { onOptionChanged("ratio", r) })
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        listOf("Fit (Letterbox)", "Center Crop (Fill)").forEach { fm ->
                            ZeltonCategoryChip(label = fm, selected = layout == fm, onClick = { onOptionChanged("layout", fm) })
                        }
                    }
                    val firstFrame = videoSummary?.frames?.firstOrNull()
                    if (firstFrame != null) {
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(ZeltonTheme.shapes.input)
                                .background(colors.backgroundSecondary),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight(0.88f)
                                    .aspectRatio(targetAspect)
                                    .clip(ZeltonTheme.shapes.small)
                                    .background(Color.Black)
                                    .border(2.dp, colors.primaryAccent, ZeltonTheme.shapes.small)
                            ) {
                                Image(
                                    bitmap = firstFrame.asImageBitmap(),
                                    contentDescription = "Aspect preview",
                                    contentScale = if (layout.contains("Crop")) ContentScale.Crop else ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Primary Action CTA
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
            leadingIcon = if (isAudio) Icons.Rounded.GraphicEq else Icons.Rounded.Movie,
            modifier = Modifier.fillMaxWidth()
        )

        if (state.isRunning) {
            ZeltonLoadingState(
                title = "Processing ${def.name}…",
                subtitle = state.progressMessage.ifBlank { "Running locally on-device" },
                progress = state.progress
            )
        }

        // 5. Output Result
        when (val res = state.result) {
            is ToolExecutionResult.Error -> ZeltonErrorBanner(message = res.message, line = res.line, column = res.column)
            is ToolExecutionResult.TextOutput -> {
                if (def.id in setOf("audio_metadata", "video_metadata")) {
                    if (res.stats.isNotEmpty()) StatSummaryStrip(stats = res.stats)
                    val rows = remember(res.text) {
                        res.text.lines().mapNotNull { ln ->
                            val idx = ln.indexOf(':')
                            if (idx > 0) ln.substring(0, idx).trim() to ln.substring(idx + 1).trim() else null
                        }
                    }
                    SpecTableCard(title = "Verified Stream Specs", rows = rows)
                } else {
                    WorkbenchTextResultCard(
                        title = "Output",
                        result = res,
                        onCopyText = onCopyText,
                        onExportText = onExportText,
                        onShareText = onShareText
                    )
                }
            }
            is ToolExecutionResult.FileOutput -> {
                WorkbenchStandardFileResult(
                    def = def,
                    result = res,
                    onSaveFile = onSaveFile,
                    onShareFile = onShareFile,
                    onViewFile = onViewFile,
                    onSaveAllToNewFolder = onSaveAllToNewFolder,
                    onDownloadAllAsZip = onDownloadAllAsZip,
                    gridImages = def.id in setOf("gif_frames", "video_thumbnail", "video_frame_capture")
                )
            }
            null -> Unit
        }
    }
}
