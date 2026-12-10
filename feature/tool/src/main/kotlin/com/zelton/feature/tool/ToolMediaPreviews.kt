package com.zelton.feature.tool

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.Settings
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zelton.core.io.SafFileHelper
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonCategoryIcon
import com.zelton.designsystem.components.ZeltonOutlinedButton
import com.zelton.designsystem.components.ZeltonSecondaryButton
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.designsystem.typography.ZeltonMonoStyle
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.StatItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

internal data class ImageMetadataInfo(
    val width: Int,
    val height: Int
)

internal data class PdfPreviewSummary(
    val pageCount: Int,
    val firstPageBitmap: Bitmap?
)

internal data class VideoPreviewInfo(
    val thumbnail: Bitmap?,
    val durationMs: Long?,
    val width: Int?,
    val height: Int?
)

internal data class AudioMetadataInfo(
    val durationMs: Long?,
    val bitrateKbps: Int?
)

@Composable
internal fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

@Composable
internal fun rememberMotionDuration(ms: Int = 250): Int {
    return if (rememberReducedMotionEnabled()) 0 else ms
}

@Composable
internal fun rememberImageDimensions(uriString: String?): ImageMetadataInfo? {
    val context = LocalContext.current
    return produceState<ImageMetadataInfo?>(initialValue = null, uriString) {
        if (uriString.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                openInputStreamForUri(context, uriString)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                }
                if (opts.outWidth > 0 && opts.outHeight > 0) {
                    ImageMetadataInfo(opts.outWidth, opts.outHeight)
                } else {
                    null
                }
            }.getOrNull()
        }
    }.value
}

@Composable
internal fun rememberPdfPageCount(uriString: String): Int? {
    val context = LocalContext.current
    return produceState<Int?>(initialValue = null, uriString) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                openParcelFdForUri(context, uriString)?.use { pfd ->
                    PdfRenderer(pfd).use { renderer -> renderer.pageCount }
                }
            }.getOrNull()
        }
    }.value
}

@Composable
internal fun rememberPdfOutputPreview(filePath: String): PdfPreviewSummary? {
    return produceState<PdfPreviewSummary?>(initialValue = null, filePath) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(filePath)
                if (!file.exists() || !file.isFile) return@runCatching null
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val count = renderer.pageCount
                        val bmp = if (count > 0) {
                            renderer.openPage(0).use { page ->
                                val maxWidth = 520
                                val scale = (maxWidth.toFloat() / page.width.coerceAtLeast(1)).coerceAtMost(2f)
                                val w = (page.width * scale).toInt().coerceAtLeast(1)
                                val h = (page.height * scale).toInt().coerceAtLeast(1)
                                Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bitmap ->
                                    Canvas(bitmap).drawColor(Color.WHITE)
                                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                }
                            }
                        } else {
                            null
                        }
                        PdfPreviewSummary(pageCount = count, firstPageBitmap = bmp)
                    }
                }
            }.getOrNull()
        }
    }.value
}

@Composable
internal fun rememberVideoPreview(filePath: String): VideoPreviewInfo? {
    return produceState<VideoPreviewInfo?>(initialValue = null, filePath) {
        value = withContext(Dispatchers.IO) {
            val file = File(filePath)
            if (!file.exists() || !file.isFile) return@withContext null
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                val thumb = retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
                val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
                VideoPreviewInfo(thumb, duration, width, height)
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }
    }.value
}

@Composable
internal fun rememberAudioMetadata(filePath: String): AudioMetadataInfo? {
    return produceState<AudioMetadataInfo?>(initialValue = null, filePath) {
        value = withContext(Dispatchers.IO) {
            val file = File(filePath)
            if (!file.exists() || !file.isFile) return@withContext null
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                val bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                    ?.toIntOrNull()
                    ?.div(1000)
                AudioMetadataInfo(durationMs = duration, bitrateKbps = bitrate)
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }
    }.value
}

private fun openInputStreamForUri(context: Context, uriString: String) =
    runCatching {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file") {
            File(uri.path ?: return@runCatching null).inputStream()
        } else {
            context.contentResolver.openInputStream(uri)
        }
    }.getOrNull()

private fun openParcelFdForUri(context: Context, uriString: String): ParcelFileDescriptor? =
    runCatching {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file") {
            val file = File(uri.path ?: return@runCatching null)
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        } else {
            context.contentResolver.openFileDescriptor(uri, "r")
        }
    }.getOrNull()

internal fun formatDurationShort(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", min, sec)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StatSummaryStrip(
    stats: List<StatItem>,
    modifier: Modifier = Modifier
) {
    val colors = ZeltonTheme.colors
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
    ) {
        stats.forEach { stat ->
            ZeltonCard(elevated = false) {
                Text(
                    text = stat.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(ZeltonSpacing.xs))
                Text(
                    text = stat.value,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
            }
        }
    }
}

@Composable
internal fun FileOutputActionRow(
    file: GeneratedFile,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onView: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = file.relativePath?.takeIf { it.isNotBlank() } ?: file.displayName,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${file.mimeType} · ${SafFileHelper.formatBytes(file.sizeBytes)}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onView != null) {
                ZeltonSecondaryButton(
                    text = "View",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onView()
                    },
                    leadingIcon = Icons.Rounded.Visibility,
                    modifier = Modifier.weight(1f)
                )
            }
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
                    contentDescription = "Share ${file.displayName}",
                    tint = colors.primaryAccent
                )
            }
        }
    }
}

@Composable
internal fun AudioOutputPreviewCard(
    file: GeneratedFile,
    modifier: Modifier = Modifier
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val metadata = rememberAudioMetadata(file.filePath)
    var isPlaying by remember(file.filePath) { mutableStateOf(false) }
    var progress by remember(file.filePath) { mutableFloatStateOf(0f) }
    var positionMs by remember(file.filePath) { mutableIntStateOf(0) }
    var durationMs by remember(file.filePath) { mutableIntStateOf(0) }

    val playerHolder = remember(file.filePath) {
        object {
            var player: MediaPlayer? = null
        }
    }

    DisposableEffect(file.filePath) {
        onDispose {
            runCatching { playerHolder.player?.stop() }
            runCatching { playerHolder.player?.release() }
            playerHolder.player = null
            isPlaying = false
        }
    }

    LaunchedEffect(isPlaying, file.filePath) {
        while (isPlaying) {
            val mp = playerHolder.player
            if (mp != null && mp.isPlaying) {
                val dur = mp.duration.coerceAtLeast(1)
                val pos = mp.currentPosition.coerceIn(0, dur)
                durationMs = dur
                positionMs = pos
                progress = (pos.toFloat() / dur).coerceIn(0f, 1f)
            }
            delay(100)
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ZeltonTheme.shapes.input,
        color = colors.surfaceElevated,
        contentColor = colors.textPrimary
    ) {
        Column(modifier = Modifier.padding(ZeltonSpacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZeltonCategoryIcon(categoryId = "audio", showContainer = true)
                Spacer(Modifier.width(ZeltonSpacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = file.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val metaText = buildList {
                        metadata?.durationMs?.let { add(formatDurationShort(it)) }
                        metadata?.bitrateKbps?.let { add("$it kbps") }
                        add(SafFileHelper.formatBytes(file.sizeBytes))
                    }.joinToString(" · ")
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
                IconButton(onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (isPlaying) {
                        runCatching { playerHolder.player?.pause() }
                        isPlaying = false
                    } else {
                        runCatching {
                            val mp = playerHolder.player ?: MediaPlayer().apply {
                                setDataSource(file.filePath)
                                prepare()
                                setOnCompletionListener {
                                    isPlaying = false
                                    progress = 0f
                                    positionMs = 0
                                }
                            }.also { playerHolder.player = it }
                            durationMs = mp.duration.coerceAtLeast(1)
                            mp.start()
                            isPlaying = true
                        }.onFailure {
                            isPlaying = false
                        }
                    }
                }) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                        tint = colors.primaryAccent
                    )
                }
            }
            if (isPlaying || progress > 0f) {
                Spacer(Modifier.height(ZeltonSpacing.sm))
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.primaryAccent,
                    trackColor = colors.border
                )
                Spacer(Modifier.height(ZeltonSpacing.xs))
                Text(
                    text = "${formatDurationShort(positionMs.toLong())} / ${formatDurationShort(durationMs.toLong())}",
                    style = ZeltonMonoStyle,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@Composable
internal fun VideoOutputPreviewCard(
    file: GeneratedFile,
    modifier: Modifier = Modifier
) {
    val colors = ZeltonTheme.colors
    val preview = rememberVideoPreview(file.filePath)
    if (preview != null) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
        ) {
            if (preview.thumbnail != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ZeltonTheme.shapes.input)
                        .background(colors.surfaceElevated)
                ) {
                    Image(
                        bitmap = preview.thumbnail.asImageBitmap(),
                        contentDescription = file.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    )
                    if (preview.durationMs != null) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(ZeltonSpacing.sm),
                            shape = ZeltonTheme.shapes.small,
                            color = colors.backgroundPrimary.copy(alpha = 0.85f),
                            contentColor = colors.textPrimary
                        ) {
                            Text(
                                text = formatDurationShort(preview.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = ZeltonSpacing.sm, vertical = ZeltonSpacing.xs)
                            )
                        }
                    }
                }
            }
            val details = buildList {
                if (preview.width != null && preview.height != null) {
                    add("${preview.width}×${preview.height}")
                }
                preview.durationMs?.let { add(formatDurationShort(it)) }
                add(SafFileHelper.formatBytes(file.sizeBytes))
            }.joinToString(" · ")
            if (details.isNotBlank()) {
                Text(
                    text = details,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@Composable
internal fun PdfOutputPreviewCard(
    file: GeneratedFile,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = ZeltonTheme.colors
    val preview = rememberPdfOutputPreview(file.filePath)
    if (preview?.firstPageBitmap != null) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ZeltonTheme.shapes.input)
                    .background(colors.surfaceElevated)
                    .then(
                        if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
                    )
                    .padding(ZeltonSpacing.sm),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = preview.firstPageBitmap.asImageBitmap(),
                    contentDescription = "First page preview of ${file.displayName}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(ZeltonTheme.shapes.small)
                )
            }
            Text(
                text = "Page 1 preview · ${preview.pageCount} page(s) · ${SafFileHelper.formatBytes(file.sizeBytes)}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }
    }
}
