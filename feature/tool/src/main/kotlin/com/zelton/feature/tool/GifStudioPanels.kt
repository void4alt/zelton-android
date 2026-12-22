package com.zelton.feature.tool

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

private data class VideoStudioMeta(
    val durationSec: Double,
    val width: Int,
    val height: Int,
    val filmstrip: List<Bitmap>,
    val previewFrame: Bitmap?
)

@Composable
private fun rememberVideoStudioMeta(
    uriString: String?,
    previewAtSec: Double
): VideoStudioMeta? {
    val context = LocalContext.current
    return produceState<VideoStudioMeta?>(initialValue = null, uriString, (previewAtSec * 2).roundToInt()) {
        if (uriString.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(context, Uri.parse(uriString))
                val durMs = (mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 3000L)
                    .coerceAtLeast(500L)
                val w = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                val h = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                val strip = (0 until 6).mapNotNull { idx ->
                    val us = ((durMs * (idx + 0.5)) / 6.0 * 1000.0).toLong()
                    mmr.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { raw ->
                        scalePreviewThumb(raw, 160)
                    }
                }
                val previewUs = (previewAtSec.coerceIn(0.0, durMs / 1000.0) * 1_000_000.0).toLong()
                val frame = mmr.getFrameAtTime(previewUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { raw ->
                    scalePreviewThumb(raw, 640)
                }
                VideoStudioMeta(
                    durationSec = durMs / 1000.0,
                    width = w,
                    height = h,
                    filmstrip = strip,
                    previewFrame = frame
                )
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { mmr.release() }
            }
        }
    }.value
}

@Composable
internal fun rememberImagePreviewBitmap(uriString: String?): Bitmap? {
    val context = LocalContext.current
    return produceState<Bitmap?>(initialValue = null, uriString) {
        if (uriString.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            decodePreviewBitmap(context, uriString, 640)
        }
    }.value
}

internal fun decodePreviewBitmap(context: Context, uriString: String, maxSide: Int): Bitmap? =
    runCatching {
        val uri = Uri.parse(uriString)
        val openStream = {
            if (uri.scheme == "file") File(uri.path ?: "").inputStream()
            else context.contentResolver.openInputStream(uri)
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val rawMax = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (rawMax / sample > maxSide * 2) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        openStream()?.use { BitmapFactory.decodeStream(it, null, opts) }?.let { bmp ->
            scalePreviewThumb(bmp, maxSide)
        }
    }.getOrNull()

private fun scalePreviewThumb(raw: Bitmap, maxSide: Int): Bitmap {
    val curMax = maxOf(raw.width, raw.height).coerceAtLeast(1)
    if (curMax <= maxSide) return raw
    val ratio = maxSide.toFloat() / curMax
    val targetW = (raw.width * ratio).roundToInt().coerceAtLeast(1)
    val targetH = (raw.height * ratio).roundToInt().coerceAtLeast(1)
    val scaled = Bitmap.createScaledBitmap(raw, targetW, targetH, true)
    if (scaled !== raw && !raw.isRecycled) raw.recycle()
    return scaled
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VideoToGifStudioPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    onPickVideo: () -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit,
    onShowMessage: (String, Boolean) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val selected = state.selectedFiles.firstOrNull()

    val startSec = state.options["startSec"]?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val endSecOpt = state.options["endSec"]?.toDoubleOrNull()
    val durationOpt = state.options["durationSec"]?.toDoubleOrNull()
    val meta = rememberVideoStudioMeta(selected?.uriString, startSec)

    val maxVideoSec = (meta?.durationSec ?: 15.0).coerceAtLeast(1.0)
    val effectiveEndSec = (endSecOpt ?: (startSec + (durationOpt ?: 3.0))).coerceIn(
        (startSec + 0.5).coerceAtMost(maxVideoSec),
        maxVideoSec
    )
    val speed = state.options["speed"] ?: "1x"
    val fps = (state.options["fps"]?.toFloatOrNull() ?: 10f).coerceIn(4f, 15f)
    val widthPx = state.options["widthPx"] ?: "360 px"
    val loopMode = state.options["loopMode"] ?: "Infinite"
    val dither = state.options["dither"]?.toBooleanStrictOrNull() ?: true

    val captionEnabled = state.options["captionEnabled"]?.toBooleanStrictOrNull() ?: false
    val captionText = state.options["captionText"].orEmpty()
    val captionPosition = state.options["captionPosition"] ?: "Top"
    val captionTheme = state.options["captionTheme"] ?: "White"
    val captionSize = state.options["captionSize"] ?: "Medium"
    val captionAlign = state.options["captionAlign"] ?: "Center"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        // 1. Video picker + filmstrip timeline
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    Icon(Icons.Rounded.Movie, contentDescription = null, tint = colors.primaryAccent)
                    Text("Source Video", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                }
                if (selected != null) {
                    ZeltonTextButton(
                        text = "Change",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPickVideo()
                        }
                    )
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))

            if (selected == null) {
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPickVideo()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = ZeltonTheme.shapes.input,
                    color = colors.surfaceElevated,
                    border = BorderStroke(ZeltonSpacing.borderWidth, colors.primaryAccent.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = ZeltonSpacing.xxl, horizontal = ZeltonSpacing.lg),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VideoLibrary,
                            contentDescription = null,
                            tint = colors.primaryAccent,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Pick an MP4 / MOV / WebM clip",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Scrub frames, tune FPS/width, add an ezgif-style caption box & export animated GIF",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        ZeltonPrimaryButton(
                            text = "Choose Video",
                            onClick = onPickVideo,
                            leadingIcon = Icons.Rounded.VideoLibrary
                        )
                    }
                }
            } else {
                Text(
                    text = selected.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val metaLine = buildList {
                    meta?.let {
                        if (it.width > 0 && it.height > 0) add("${it.width}×${it.height}")
                        add(String.format(Locale.US, "%.1fs", it.durationSec))
                    }
                    if (selected.sizeBytes >= 0) add(SafFileHelper.formatBytes(selected.sizeBytes))
                }.joinToString(" · ")
                if (metaLine.isNotBlank()) {
                    Text(metaLine, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                }

                if (meta != null && meta.filmstrip.isNotEmpty()) {
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(ZeltonTheme.shapes.small)
                            .background(colors.backgroundSecondary)
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        meta.filmstrip.forEachIndexed { idx, bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Timeline frame ${idx + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable {
                                        val tappedSec = (meta.durationSec * idx) / meta.filmstrip.size
                                        onOptionChanged("startSec", String.format(Locale.US, "%.1f", tappedSec))
                                    }
                            )
                        }
                    }
                }
            }
        }

        // 2. Trim, speed, FPS, width, loop, dither
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("GIF Timeline & Encoding", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.md))

            ZeltonSlider(
                label = "Start Time",
                value = startSec.toFloat().coerceIn(0f, (maxVideoSec - 0.5).coerceAtLeast(0.5).toFloat()),
                onValueChange = { next ->
                    val clampedStart = next.toDouble().coerceIn(0.0, (maxVideoSec - 0.5).coerceAtLeast(0.0))
                    onOptionChanged("startSec", String.format(Locale.US, "%.1f", clampedStart))
                    val nextEnd = effectiveEndSec.coerceAtLeast(clampedStart + 0.5).coerceAtMost(maxVideoSec)
                    onOptionChanged("endSec", String.format(Locale.US, "%.1f", nextEnd))
                    onOptionChanged("durationSec", ((nextEnd - clampedStart).roundToInt().coerceIn(1, 10)).toString())
                },
                valueRange = 0f..(maxVideoSec - 0.5).coerceAtLeast(1.0).toFloat(),
                step = 0.5f,
                unit = "s"
            )
            Spacer(Modifier.height(ZeltonSpacing.sm))
            ZeltonSlider(
                label = "End Time",
                value = effectiveEndSec.toFloat().coerceIn(0.5f, maxVideoSec.toFloat().coerceAtLeast(1f)),
                onValueChange = { next ->
                    val clampedEnd = next.toDouble().coerceIn((startSec + 0.5).coerceAtMost(maxVideoSec), maxVideoSec)
                    onOptionChanged("endSec", String.format(Locale.US, "%.1f", clampedEnd))
                    onOptionChanged("durationSec", ((clampedEnd - startSec).roundToInt().coerceIn(1, 10)).toString())
                },
                valueRange = 0.5f..maxVideoSec.toFloat().coerceAtLeast(1f),
                step = 0.5f,
                unit = "s"
            )
            Text(
                text = "Clip window: ${String.format(Locale.US, "%.1f", startSec)}s → ${String.format(Locale.US, "%.1f", effectiveEndSec)}s (${String.format(Locale.US, "%.1f", (effectiveEndSec - startSec).coerceAtLeast(0.5))}s)",
                style = ZeltonMonoStyle,
                color = colors.primaryAccent
            )

            Spacer(Modifier.height(ZeltonSpacing.md))
            Text("Playback Speed", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                listOf("0.5x", "1x", "1.5x", "2x").forEach { sp ->
                    ZeltonCategoryChip(
                        label = sp,
                        selected = speed == sp,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOptionChanged("speed", sp)
                        }
                    )
                }
            }

            Spacer(Modifier.height(ZeltonSpacing.md))
            ZeltonSlider(
                label = "Frame Rate",
                value = fps,
                onValueChange = { onOptionChanged("fps", it.roundToInt().toString()) },
                valueRange = 4f..15f,
                step = 1f,
                unit = "fps"
            )

            Spacer(Modifier.height(ZeltonSpacing.sm))
            Text("Output Width", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                listOf("240 px", "360 px", "480 px", "640 px").forEach { w ->
                    ZeltonCategoryChip(
                        label = w,
                        selected = widthPx == w,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOptionChanged("widthPx", w)
                        }
                    )
                }
            }

            Spacer(Modifier.height(ZeltonSpacing.md))
            Text("Loop Mode", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                listOf("Infinite", "Play Once", "Boomerang").forEach { lm ->
                    ZeltonCategoryChip(
                        label = lm,
                        selected = loopMode == lm,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOptionChanged("loopMode", lm)
                        }
                    )
                }
            }

            Spacer(Modifier.height(ZeltonSpacing.sm))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Switch) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOptionChanged("dither", (!dither).toString())
                    }
                    .padding(vertical = ZeltonSpacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Floyd-Steinberg Dithering", style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                    Text("Smoother gradients in 256-color GIF palette", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                Switch(
                    checked = dither,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onPrimaryAccent,
                        checkedTrackColor = colors.primaryAccent
                    )
                )
            }
        }

        // 3. White Box + Caption Text card + WYSIWYG preview
        GifCaptionBoxEditorCard(
            previewBitmap = meta?.previewFrame,
            captionEnabled = captionEnabled,
            captionText = captionText,
            captionPosition = captionPosition,
            captionTheme = captionTheme,
            captionSize = captionSize,
            captionAlign = captionAlign,
            onOptionChanged = onOptionChanged
        )

        // 4. Primary CTA
        ZeltonPrimaryButton(
            text = def.actionLabel,
            onClick = {
                focusManager.clearFocus()
                keyboard?.hide()
                if (selected == null) {
                    onShowMessage("Select a video file first", true)
                } else {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onRunNow()
                }
            },
            enabled = !state.isRunning,
            isLoading = state.isRunning,
            leadingIcon = Icons.Rounded.GifBox,
            modifier = Modifier.fillMaxWidth()
        )

        if (state.isRunning) {
            ZeltonLoadingState(
                title = "Encoding animated GIF…",
                subtitle = state.progressMessage.ifBlank { "Quantizing palette & frames on-device" },
                progress = state.progress
            )
        }

        GifResultSection(
            result = state.result,
            onSaveFile = onSaveFile,
            onShareFile = onShareFile,
            onViewFile = onViewFile
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ImageToGifStudioPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    onPickImages: () -> Unit,
    onRemoveFile: (Int) -> Unit,
    onMoveFile: (Int, Int) -> Unit,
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

    val fps = (state.options["fps"]?.toFloatOrNull() ?: 4f).coerceIn(1f, 20f)
    val delayMs = (1000f / fps.coerceAtLeast(1f)).roundToInt()
    val fitMode = state.options["fitMode"] ?: "Contain White"
    val widthPx = state.options["widthPx"] ?: "480 px"
    val loopMode = state.options["loopMode"] ?: "Infinite"
    val dither = state.options["dither"]?.toBooleanStrictOrNull() ?: true

    val captionEnabled = state.options["captionEnabled"]?.toBooleanStrictOrNull() ?: false
    val captionText = state.options["captionText"].orEmpty()
    val captionPosition = state.options["captionPosition"] ?: "Top"
    val captionTheme = state.options["captionTheme"] ?: "White"
    val captionSize = state.options["captionSize"] ?: "Medium"
    val captionAlign = state.options["captionAlign"] ?: "Center"

    val firstFramePreview = rememberImagePreviewBitmap(state.selectedFiles.firstOrNull()?.uriString)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        // 1. Frame queue with thumbnails & reorder controls
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Frames (${state.selectedFiles.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                ZeltonPrimaryButton(
                    text = if (state.selectedFiles.isEmpty()) "Add Images" else "Add More",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPickImages()
                    },
                    leadingIcon = Icons.Rounded.AddPhotoAlternate
                )
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))

            if (state.selectedFiles.isEmpty()) {
                Text(
                    text = "Pick 2 to 50 photos or frames. Reorder frames, set speed & fit, and optionally add a top/bottom white caption box.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                    contentPadding = PaddingValues(vertical = ZeltonSpacing.xs)
                ) {
                    itemsIndexed(state.selectedFiles, key = { idx, item -> "${idx}_${item.uriString}" }) { idx, file ->
                        Surface(
                            shape = ZeltonTheme.shapes.input,
                            color = colors.surfaceElevated,
                            border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(126.dp)
                                    .padding(ZeltonSpacing.xs),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    AsyncImage(
                                        model = Uri.parse(file.uriString),
                                        contentDescription = file.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(82.dp)
                                            .clip(ZeltonTheme.shapes.small)
                                    )
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(4.dp),
                                        shape = ZeltonTheme.shapes.small,
                                        color = colors.backgroundPrimary.copy(alpha = 0.85f)
                                    ) {
                                        Text(
                                            text = "#${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.primaryAccent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = file.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    IconButton(
                                        onClick = { onMoveFile(idx, idx - 1) },
                                        enabled = idx > 0,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move earlier", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onMoveFile(idx, idx + 1) },
                                        enabled = idx < state.selectedFiles.lastIndex,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move later", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onRemoveFile(idx) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove frame", modifier = Modifier.size(16.dp), tint = colors.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Speed, Fit, Width, Loop, Dither
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("Animation & Fit", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.md))
            ZeltonSlider(
                label = "Frame Rate (${delayMs} ms/frame)",
                value = fps,
                onValueChange = { next ->
                    val cleanFps = next.roundToInt().coerceIn(1, 20)
                    onOptionChanged("fps", cleanFps.toString())
                    onOptionChanged("delayMs", (1000 / cleanFps).toString())
                },
                valueRange = 1f..20f,
                step = 1f,
                unit = "fps"
            )
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Text("Frame Aspect Fit", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                listOf("Contain White", "Contain Black", "Center Crop", "Match First").forEach { mode ->
                    ZeltonCategoryChip(
                        label = mode,
                        selected = fitMode == mode,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOptionChanged("fitMode", mode)
                        }
                    )
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.md))
            Text("GIF Width", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                listOf("320 px", "480 px", "640 px").forEach { w ->
                    ZeltonCategoryChip(
                        label = w,
                        selected = widthPx == w,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOptionChanged("widthPx", w)
                        }
                    )
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.md))
            Text("Loop Mode", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                listOf("Infinite", "Play Once", "Boomerang").forEach { lm ->
                    ZeltonCategoryChip(
                        label = lm,
                        selected = loopMode == lm,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOptionChanged("loopMode", lm)
                        }
                    )
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Switch) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOptionChanged("dither", (!dither).toString())
                    }
                    .padding(vertical = ZeltonSpacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Floyd-Steinberg Dithering", style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                Switch(
                    checked = dither,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onPrimaryAccent,
                        checkedTrackColor = colors.primaryAccent
                    )
                )
            }
        }

        // 3. White Box + Caption Text over Frame #1
        GifCaptionBoxEditorCard(
            previewBitmap = firstFramePreview,
            captionEnabled = captionEnabled,
            captionText = captionText,
            captionPosition = captionPosition,
            captionTheme = captionTheme,
            captionSize = captionSize,
            captionAlign = captionAlign,
            onOptionChanged = onOptionChanged
        )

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
            leadingIcon = Icons.Rounded.GifBox,
            modifier = Modifier.fillMaxWidth()
        )

        if (state.isRunning) {
            ZeltonLoadingState(
                title = "Building animated GIF…",
                subtitle = state.progressMessage.ifBlank { "Quantizing frames on-device" },
                progress = state.progress
            )
        }

        GifResultSection(
            result = state.result,
            onSaveFile = onSaveFile,
            onShareFile = onShareFile,
            onViewFile = onViewFile
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GifCaptionBoxEditorCard(
    previewBitmap: Bitmap?,
    captionEnabled: Boolean,
    captionText: String,
    captionPosition: String,
    captionTheme: String,
    captionSize: String,
    captionAlign: String,
    onOptionChanged: (String, String) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val isDarkBox = captionTheme.contains("Dark", ignoreCase = true)
    val boxBg = if (isDarkBox) Color(0xFF111827) else Color.White
    val boxFg = if (isDarkBox) Color.White else Color(0xFF111827)
    val previewFontSp = when (captionSize) {
        "Small" -> 13.sp
        "Large" -> 20.sp
        else -> 16.sp
    }
    val previewTextAlign = if (captionAlign == "Left") TextAlign.Start else TextAlign.Center

    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Switch) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOptionChanged("captionEnabled", (!captionEnabled).toString())
                },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("White Box + Caption Text", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(
                    text = "Expands canvas cleanly above or below without cropping",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            Switch(
                checked = captionEnabled,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.onPrimaryAccent,
                    checkedTrackColor = colors.primaryAccent
                )
            )
        }

        if (captionEnabled) {
            Spacer(Modifier.height(ZeltonSpacing.md))
            OutlinedTextField(
                value = captionText,
                onValueChange = { onOptionChanged("captionText", it) },
                label = { Text("Caption text") },
                placeholder = { Text("When the code compiles on the first try") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4,
                shape = ZeltonTheme.shapes.input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryAccent,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primaryAccent
                )
            )
            Spacer(Modifier.height(ZeltonSpacing.md))
            Text("Position & Theme", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                listOf("Top", "Bottom").forEach { pos ->
                    ZeltonCategoryChip(
                        label = pos,
                        selected = captionPosition == pos,
                        onClick = { onOptionChanged("captionPosition", pos) }
                    )
                }
                val isDarkSelected = captionTheme.contains("Dark", ignoreCase = true)
                ZeltonCategoryChip(
                    label = "White Box",
                    selected = !isDarkSelected,
                    onClick = { onOptionChanged("captionTheme", "White") }
                )
                ZeltonCategoryChip(
                    label = "Dark Box",
                    selected = isDarkSelected,
                    onClick = { onOptionChanged("captionTheme", "Dark") }
                )
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Text("Size & Alignment", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                listOf("Small", "Medium", "Large").forEach { sz ->
                    ZeltonCategoryChip(
                        label = sz,
                        selected = captionSize == sz,
                        onClick = { onOptionChanged("captionSize", sz) }
                    )
                }
                listOf("Center", "Left").forEach { al ->
                    ZeltonCategoryChip(
                        label = al,
                        selected = captionAlign == al,
                        onClick = { onOptionChanged("captionAlign", al) }
                    )
                }
            }

            if (previewBitmap != null) {
                Spacer(Modifier.height(ZeltonSpacing.md))
                Text("Live Caption Box Preview", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(Modifier.height(ZeltonSpacing.xs))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ZeltonTheme.shapes.input)
                        .border(BorderStroke(ZeltonSpacing.borderWidth, colors.border), ZeltonTheme.shapes.input)
                ) {
                    val boxBlock: @Composable () -> Unit = {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(boxBg)
                                .padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.md)
                        ) {
                            Text(
                                text = captionText.ifBlank { "Your caption appears here" },
                                color = boxFg,
                                fontSize = previewFontSp,
                                fontWeight = FontWeight.Bold,
                                textAlign = previewTextAlign,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    if (captionPosition != "Bottom") boxBlock()
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "Caption preview frame",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(Color.Black)
                    )
                    if (captionPosition == "Bottom") boxBlock()
                }
            }
        }
    }
}

@Composable
private fun GifResultSection(
    result: ToolExecutionResult?,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit
) {
    val colors = ZeltonTheme.colors
    when (result) {
        is ToolExecutionResult.Error -> {
            ZeltonErrorBanner(
                message = result.message,
                line = result.line,
                column = result.column
            )
        }
        is ToolExecutionResult.FileOutput -> {
            if (result.stats.isNotEmpty()) {
                StatSummaryStrip(stats = result.stats)
            }
            ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                Text(
                    text = result.message.ifBlank { "Animated GIF Ready" },
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(ZeltonSpacing.md))
                result.files.forEach { file ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(ZeltonTheme.shapes.input)
                            .background(colors.backgroundSecondary)
                    ) {
                        AsyncImage(
                            model = File(file.filePath),
                            contentDescription = file.displayName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp)
                                .clickable { onViewFile(file) }
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(ZeltonSpacing.sm),
                            shape = RoundedCornerShape(6.dp),
                            color = colors.primaryAccent
                        ) {
                            Text(
                                text = "ANIMATED GIF",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.onPrimaryAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    FileOutputActionRow(
                        file = file,
                        onSave = { onSaveFile(file) },
                        onShare = { onShareFile(file) },
                        onView = { onViewFile(file) }
                    )
                }
            }
        }
        else -> Unit
    }
}
