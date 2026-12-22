package com.zelton.feature.tool

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zelton.core.io.SafFileHelper
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonErrorBanner
import com.zelton.designsystem.components.ZeltonFileItem
import com.zelton.designsystem.components.ZeltonFilePicker
import com.zelton.designsystem.components.ZeltonLoadingState
import com.zelton.designsystem.components.ZeltonPrimaryButton
import com.zelton.designsystem.components.ZeltonSlider
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.designsystem.typography.ZeltonMonoStyle
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ToolInputType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.abs

private data class AudioWaveformSummary(
    val durationSec: Double,
    val bars: List<Float>
)

private data class VideoTimelineSummary(
    val durationSec: Double,
    val width: Int,
    val height: Int,
    val frames: List<Bitmap>
)

@Composable
private fun rememberAudioWaveformSummary(uriString: String?): AudioWaveformSummary? {
    val context = LocalContext.current
    return produceState<AudioWaveformSummary?>(initialValue = null, uriString) {
        if (uriString.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            extractAudioWaveformBars(context, uriString, barCount = 48)
        }
    }.value
}

@Composable
private fun rememberVideoTimelineSummary(uriString: String?): VideoTimelineSummary? {
    val context = LocalContext.current
    return produceState<VideoTimelineSummary?>(initialValue = null, uriString) {
        if (uriString.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(context, Uri.parse(uriString))
                val durMs = (mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 5000L)
                    .coerceAtLeast(500L)
                val w = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                val h = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                val frames = (0 until 8).mapNotNull { idx ->
                    val us = ((durMs * (idx + 0.5)) / 8.0 * 1000.0).toLong()
                    mmr.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { raw ->
                        val maxSide = maxOf(raw.width, raw.height).coerceAtLeast(1)
                        if (maxSide > 160) {
                            val r = 160f / maxSide
                            val s = Bitmap.createScaledBitmap(raw, (raw.width * r).toInt().coerceAtLeast(1), (raw.height * r).toInt().coerceAtLeast(1), true)
                            if (s !== raw && !raw.isRecycled) raw.recycle()
                            s
                        } else raw
                    }
                }
                VideoTimelineSummary(
                    durationSec = durMs / 1000.0,
                    width = w,
                    height = h,
                    frames = frames
                )
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { mmr.release() }
            }
        }
    }.value
}

private fun extractAudioWaveformBars(context: Context, uriString: String, barCount: Int): AudioWaveformSummary? {
    val mmr = MediaMetadataRetriever()
    var durationSec = 0.0
    runCatching {
        mmr.setDataSource(context, Uri.parse(uriString))
        val durMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        durationSec = durMs / 1000.0
    }
    runCatching { mmr.release() }

    val extractor = MediaExtractor()
    var codec: MediaCodec? = null
    return try {
        extractor.setDataSource(context, Uri.parse(uriString), null)
        var trackIndex = -1
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val fmt = extractor.getTrackFormat(i)
            val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/")) {
                trackIndex = i
                format = fmt
                break
            }
        }
        if (trackIndex < 0 || format == null) {
            return AudioWaveformSummary(durationSec = durationSec.coerceAtLeast(1.0), bars = List(barCount) { 0.35f })
        }
        if (durationSec <= 0.0 && format.containsKey(MediaFormat.KEY_DURATION)) {
            durationSec = format.getLong(MediaFormat.KEY_DURATION) / 1_000_000.0
        }
        extractor.selectTrack(trackIndex)
        val mime = format.getString(MediaFormat.KEY_MIME)!!
        codec = MediaCodec.createDecoderByType(mime).apply {
            configure(format, null, null, 0)
            start()
        }
        val info = MediaCodec.BufferInfo()
        val amplitudes = ArrayList<Int>(4096)
        var sawInputEos = false
        var sawOutputEos = false
        var iterations = 0
        while (!sawOutputEos && iterations < 400 && amplitudes.size < 250_000) {
            iterations++
            if (!sawInputEos) {
                val inIdx = codec.dequeueInputBuffer(5000)
                if (inIdx >= 0) {
                    val buf = codec.getInputBuffer(inIdx)!!
                    val size = extractor.readSampleData(buf, 0)
                    if (size < 0) {
                        codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        sawInputEos = true
                    } else {
                        codec.queueInputBuffer(inIdx, 0, size, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                }
            }
            val outIdx = codec.dequeueOutputBuffer(info, 5000)
            if (outIdx >= 0) {
                if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    sawOutputEos = true
                }
                val outBuf = codec.getOutputBuffer(outIdx)
                if (outBuf != null && info.size > 0) {
                    outBuf.position(info.offset)
                    outBuf.limit(info.offset + info.size)
                    val slice = ByteArray(info.size)
                    outBuf.get(slice)
                    val sb = ByteBuffer.wrap(slice).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                    var idx = 0
                    while (idx < sb.limit()) {
                        amplitudes.add(abs(sb.get(idx).toInt()))
                        idx += 32
                    }
                }
                codec.releaseOutputBuffer(outIdx, false)
            }
        }
        val bars = if (amplitudes.isEmpty()) {
            List(barCount) { 0.3f }
        } else {
            val step = (amplitudes.size / barCount).coerceAtLeast(1)
            val peaks = (0 until barCount).map { b ->
                val start = b * step
                val end = ((b + 1) * step).coerceAtMost(amplitudes.size)
                var maxAmp = 0
                for (k in start until end) {
                    if (amplitudes[k] > maxAmp) maxAmp = amplitudes[k]
                }
                maxAmp
            }
            val maxPeak = peaks.maxOrNull()?.coerceAtLeast(1) ?: 1
            peaks.map { (it.toFloat() / maxPeak).coerceIn(0.12f, 1f) }
        }
        AudioWaveformSummary(durationSec = durationSec.coerceAtLeast(1.0), bars = bars)
    } catch (_: Throwable) {
        AudioWaveformSummary(durationSec = durationSec.coerceAtLeast(1.0), bars = List(barCount) { 0.35f })
    } finally {
        runCatching { codec?.stop() }
        runCatching { codec?.release() }
        runCatching { extractor.release() }
    }
}

@Composable
internal fun MediaTrimStudioPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    onPickMedia: () -> Unit,
    onRemoveFile: (Int) -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val isAudio = def.inputType == ToolInputType.AUDIO
    val selected = state.selectedFiles.firstOrNull()

    val audioWave = if (isAudio) rememberAudioWaveformSummary(selected?.uriString) else null
    val videoTimeline = if (!isAudio) rememberVideoTimelineSummary(selected?.uriString) else null

    val maxSec = (if (isAudio) audioWave?.durationSec else videoTimeline?.durationSec)
        ?.coerceAtLeast(1.0)
        ?: 30.0
    val startSec = (state.options["startSec"]?.toDoubleOrNull() ?: 0.0).coerceIn(0.0, (maxSec - 0.5).coerceAtLeast(0.0))
    val defaultEnd = maxSec.coerceAtMost(15.0)
    val endSec = (state.options["endSec"]?.toDoubleOrNull() ?: defaultEnd).coerceIn((startSec + 0.5).coerceAtMost(maxSec), maxSec)

    var previewPlaying by remember(selected?.uriString) { mutableStateOf(false) }
    val playerHolder = remember(selected?.uriString) {
        object {
            var player: MediaPlayer? = null
        }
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
        val pickerItems = state.selectedFiles.mapIndexed { idx, f ->
            val sizeText = if (f.sizeBytes >= 0) SafFileHelper.formatBytes(f.sizeBytes) else "Unknown size"
            ZeltonFileItem(
                id = "${idx}_${f.uriString}",
                displayName = f.displayName,
                metadataText = "${f.mimeType} · $sizeText"
            )
        }
        ZeltonFilePicker(
            title = if (isAudio) "Source Audio Track" else "Source Video Clip",
            files = pickerItems,
            isMulti = false,
            emptyHint = if (isAudio) {
                "Pick an MP3, M4A, WAV or OGG file to view waveform & trim precisely."
            } else {
                "Pick an MP4, MOV, MKV or WebM video to scrub filmstrip & trim."
            },
            onPickFiles = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPickMedia()
            },
            onRemoveFile = onRemoveFile,
            pickButtonLabel = if (selected == null) {
                if (isAudio) "Choose Audio" else "Choose Video"
            } else "Change"
        )

        if (selected != null) {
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
                        Icon(
                            imageVector = if (isAudio) Icons.Rounded.GraphicEq else Icons.Rounded.Movie,
                            contentDescription = null,
                            tint = colors.primaryAccent
                        )
                        Text("Timeline Scrubber", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    if (isAudio) {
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
                                    mp.seekTo((startSec * 1000).toInt())
                                    mp.start()
                                    previewPlaying = true
                                }.onFailure { previewPlaying = false }
                            }
                        }) {
                            Icon(
                                imageVector = if (previewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (previewPlaying) "Pause audio" else "Play from trim start",
                                tint = colors.primaryAccent
                            )
                        }
                    }
                }

                Spacer(Modifier.height(ZeltonSpacing.sm))

                if (isAudio && audioWave != null) {
                    val accent = colors.primaryAccent
                    val muted = colors.border
                    val startFrac = (startSec / maxSec).toFloat().coerceIn(0f, 1f)
                    val endFrac = (endSec / maxSec).toFloat().coerceIn(startFrac, 1f)
                    Surface(
                        shape = ZeltonTheme.shapes.input,
                        color = colors.backgroundSecondary,
                        border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .padding(horizontal = ZeltonSpacing.sm, vertical = ZeltonSpacing.sm)
                        ) {
                            val bars = audioWave.bars
                            val barW = size.width / (bars.size * 1.6f)
                            val gap = barW * 0.6f
                            bars.forEachIndexed { idx, amp ->
                                val frac = idx.toFloat() / bars.size.coerceAtLeast(1)
                                val inWindow = frac in startFrac..endFrac
                                val h = (amp * size.height).coerceAtLeast(4f)
                                val x = idx * (barW + gap)
                                val y = (size.height - h) / 2f
                                drawRect(
                                    color = if (inWindow) accent else muted,
                                    topLeft = Offset(x, y),
                                    size = Size(barW, h)
                                )
                            }
                        }
                    }
                } else if (!isAudio && videoTimeline != null && videoTimeline.frames.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(ZeltonTheme.shapes.input)
                            .background(colors.backgroundSecondary)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val startFrac = (startSec / maxSec).coerceIn(0.0, 1.0)
                        val endFrac = (endSec / maxSec).coerceIn(startFrac, 1.0)
                        videoTimeline.frames.forEachIndexed { idx, bmp ->
                            val frac = (idx + 0.5) / videoTimeline.frames.size
                            val inWindow = frac in startFrac..endFrac
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Frame ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                )
                                if (!inWindow) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f))
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(ZeltonSpacing.md))

                ZeltonSlider(
                    label = "Start Time",
                    value = startSec.toFloat(),
                    onValueChange = { next ->
                        val cleanStart = next.toDouble().coerceIn(0.0, (maxSec - 0.5).coerceAtLeast(0.0))
                        onOptionChanged("startSec", String.format(Locale.US, "%.1f", cleanStart))
                        if (endSec <= cleanStart + 0.4) {
                            onOptionChanged("endSec", String.format(Locale.US, "%.1f", (cleanStart + 0.5).coerceAtMost(maxSec)))
                        }
                    },
                    valueRange = 0f..(maxSec - 0.5).coerceAtLeast(0.5).toFloat(),
                    step = 0.5f,
                    unit = "s"
                )

                Spacer(Modifier.height(ZeltonSpacing.sm))

                ZeltonSlider(
                    label = "End Time",
                    value = endSec.toFloat(),
                    onValueChange = { next ->
                        val cleanEnd = next.toDouble().coerceIn((startSec + 0.5).coerceAtMost(maxSec), maxSec)
                        onOptionChanged("endSec", String.format(Locale.US, "%.1f", cleanEnd))
                    },
                    valueRange = 0.5f..maxSec.toFloat().coerceAtLeast(1f),
                    step = 0.5f,
                    unit = "s"
                )

                Spacer(Modifier.height(ZeltonSpacing.sm))
                val keptSec = (endSec - startSec).coerceAtLeast(0.0)
                Text(
                    text = "Trimmed clip: ${String.format(Locale.US, "%.1f", startSec)}s → ${String.format(Locale.US, "%.1f", endSec)}s (${String.format(Locale.US, "%.1f", keptSec)}s kept of ${String.format(Locale.US, "%.1f", maxSec)}s)",
                    style = ZeltonMonoStyle,
                    color = colors.primaryAccent
                )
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
            leadingIcon = Icons.Rounded.ContentCut,
            modifier = Modifier.fillMaxWidth()
        )

        if (state.isRunning) {
            ZeltonLoadingState(
                title = "Trimming ${if (isAudio) "audio" else "video"}…",
                subtitle = state.progressMessage.ifBlank { "Exporting clip on-device" },
                progress = state.progress
            )
        }

        when (val res = state.result) {
            is ToolExecutionResult.Error -> ZeltonErrorBanner(message = res.message, line = res.line, column = res.column)
            is ToolExecutionResult.FileOutput -> {
                if (res.stats.isNotEmpty()) StatSummaryStrip(stats = res.stats)
                ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                    Text(
                        text = res.message.ifBlank { "Clip Ready" },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
                        res.files.forEach { file ->
                            if (file.mimeType.startsWith("audio/")) {
                                AudioOutputPreviewCard(file = file)
                            } else if (file.mimeType.startsWith("video/")) {
                                VideoOutputPreviewCard(file = file)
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
            else -> Unit
        }
    }
}
