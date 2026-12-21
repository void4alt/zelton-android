package com.zelton.tools.video

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.StatItem
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ZeltonTool
import com.zelton.tools.image.ImageEngine
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet
import dagger.multibindings.StringKey
import kotlinx.coroutines.CancellationException
import java.io.File
import java.nio.ByteBuffer
import java.util.Locale
import javax.inject.Inject

class VideoToGifConverterTool @Inject constructor(
    @ApplicationContext private val context: Context,
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = VideoDescriptors.videoGifPro
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a video file")
        val targetW = request.optionString("widthPx", "360 px").substringBefore(' ').toIntOrNull()?.coerceIn(160, 640) ?: 360
        val startSec = request.optionString("startSec", "0").trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val durationSec = request.optionInt("durationSec", 3).coerceIn(1, 8)
        val fps = request.optionInt("fps", 10).coerceIn(2, 15)

        val mmr = MediaMetadataRetriever()
        val frames = mutableListOf<Bitmap>()
        var out: File? = null
        return try {
            mmr.setDataSource(context, Uri.parse(uri))
            val totalFrames = (durationSec * fps).coerceAtMost(60)
            val stepUs = 1_000_000L / fps
            val startUs = (startSec * 1_000_000.0).toLong()
            for (i in 0 until totalFrames) {
                onProgress((i + 1f) / totalFrames, "Encoding frame ${i + 1}/$totalFrames…")
                val raw = mmr.getFrameAtTime(startUs + i * stepUs, MediaMetadataRetriever.OPTION_CLOSEST) ?: continue
                if (raw.width <= 0 || raw.height <= 0) {
                    raw.recycle(); continue
                }
                val targetH = ((targetW.toDouble() / raw.width) * raw.height).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(raw, targetW, targetH, true)
                if (scaled !== raw) raw.recycle()
                frames.add(scaled)
            }
            if (frames.isEmpty()) return ToolExecutionResult.Error("No video frames could be decoded")
            out = saf.createOutputFile("video_converted_${targetW}w.gif")
            out.outputStream().use { GifCodec.encodeAnimatedGif(frames, 100 / fps, it) }
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(out.absolutePath, out.name, "image/gif", out.length())),
                stats = listOf(StatItem("Frames", frames.size.toString()), StatItem("Width", "${targetW}px")),
                message = "Converted clip to ${frames.size}-frame GIF"
            )
        } catch (ce: CancellationException) {
            out?.delete(); throw ce
        } catch (e: Exception) {
            out?.delete()
            ToolExecutionResult.Error("Video to GIF failed: ${e.message}")
        } finally {
            frames.forEach { if (!it.isRecycled) it.recycle() }
            runCatching { mmr.release() }
        }
    }
}

class VideoSubtitleExtractorTool @Inject constructor(
    @ApplicationContext private val context: Context
) : ZeltonTool {
    override val definition = VideoDescriptors.subtitleExtractor
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a video file")
        val asVtt = request.optionString("format", "SRT") == "WebVTT"
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(context, Uri.parse(uri), null)
            var textTrack = -1
            var trackMime = ""
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("text/") || mime.contains("subrip", true) || mime.contains("vtt", true) || mime.contains("ttml", true) || mime.contains("tx3g", true)) {
                    textTrack = i
                    trackMime = mime
                    break
                }
            }
            if (textTrack < 0) {
                return ToolExecutionResult.Error("No embedded subtitle or timed-text track found in this video (${extractor.trackCount} audio/video track(s) inspected)")
            }
            extractor.selectTrack(textTrack)
            val buf = ByteBuffer.allocate(256 * 1024)
            val cues = mutableListOf<Triple<Long, Long, String>>()
            while (true) {
                val size = extractor.readSampleData(buf, 0)
                if (size < 0) break
                val startUs = extractor.sampleTime
                val bytes = ByteArray(size)
                buf.position(0)
                buf.get(bytes)
                val text = bytes.toString(Charsets.UTF_8).trim().replace("\u0000", "")
                if (text.isNotEmpty()) {
                    cues.add(Triple(startUs, startUs + 2_500_000L, text))
                }
                buf.clear()
                extractor.advance()
            }
            if (cues.isEmpty()) {
                return ToolExecutionResult.Error("Subtitle track ($trackMime) was present but contained no readable text cues")
            }
            val out = buildString {
                if (asVtt) appendLine("WEBVTT\n")
                cues.forEachIndexed { idx, (sUs, eUs, txt) ->
                    if (!asVtt) appendLine("${idx + 1}")
                    appendLine("${fmtSubTime(sUs, asVtt)} --> ${fmtSubTime(eUs, asVtt)}")
                    appendLine(txt)
                    appendLine()
                }
            }.trimEnd()
            ToolExecutionResult.TextOutput(
                text = out,
                extension = if (asVtt) "vtt" else "srt",
                stats = listOf(StatItem("Cues", cues.size.toString()), StatItem("Track", trackMime))
            )
        } catch (e: Exception) {
            ToolExecutionResult.Error("Subtitle extraction failed: ${e.message}")
        } finally {
            runCatching { extractor.release() }
        }
    }

    private fun fmtSubTime(us: Long, vtt: Boolean): String {
        val ms = (us / 1000L).coerceAtLeast(0L)
        val hrs = ms / 3_600_000
        val mins = (ms % 3_600_000) / 60_000
        val secs = (ms % 60_000) / 1000
        val rem = ms % 1000
        val sep = if (vtt) '.' else ','
        return String.format(Locale.US, "%02d:%02d:%02d%c%03d", hrs, mins, secs, sep, rem)
    }
}

class VideoFrameCaptureTool @Inject constructor(
    @ApplicationContext private val context: Context,
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = VideoDescriptors.frameCapture
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a video file")
        val tsList = request.optionString("timestamps", "0.2, 0.8")
            .split(',')
            .mapNotNull { it.trim().toDoubleOrNull()?.takeIf { d -> d.isFinite() && d >= 0.0 } }
            .take(12)
        if (tsList.isEmpty()) return ToolExecutionResult.Error("Enter at least one valid timestamp in seconds (e.g. 0.5, 2.0)")

        val mmr = MediaMetadataRetriever()
        val files = mutableListOf<GeneratedFile>()
        return try {
            mmr.setDataSource(context, Uri.parse(uri))
            tsList.forEachIndexed { idx, sec ->
                onProgress((idx + 1f) / tsList.size, "Capturing @ ${sec}s…")
                val bmp = mmr.getFrameAtTime((sec * 1_000_000.0).toLong(), MediaMetadataRetriever.OPTION_CLOSEST)
                if (bmp != null) {
                    try {
                        files.add(ImageEngine.saveBitmap(saf, bmp, "frame_${idx + 1}_${sec}s", "PNG", 100))
                    } finally {
                        if (!bmp.isRecycled) bmp.recycle()
                    }
                }
            }
            if (files.isEmpty()) return ToolExecutionResult.Error("Unable to capture frames at requested timestamps")
            ToolExecutionResult.FileOutput(files, stats = listOf(StatItem("Captured", files.size.toString())), message = "Captured ${files.size} PNG frame(s)")
        } catch (ce: CancellationException) {
            files.forEach { File(it.filePath).delete() }; throw ce
        } catch (e: Exception) {
            files.forEach { File(it.filePath).delete() }
            ToolExecutionResult.Error("Frame capture failed: ${e.message}")
        } finally {
            runCatching { mmr.release() }
        }
    }
}

class VideoAspectRatioTool @Inject constructor(
    @ApplicationContext private val context: Context,
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = VideoDescriptors.aspectRatio

    @OptIn(UnstableApi::class)
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a video file")
        val ratioLabel = request.optionString("ratio", "9:16 Vertical (Shorts/Reels)")
        val ratio = when {
            ratioLabel.startsWith("16:9") -> 16f / 9f
            ratioLabel.startsWith("1:1") -> 1f
            ratioLabel.startsWith("4:5") -> 4f / 5f
            else -> 9f / 16f
        }
        val layoutMode = if (request.optionString("layout", "").contains("Crop")) {
            Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
        } else {
            Presentation.LAYOUT_SCALE_TO_FIT
        }
        var outFile: File? = null
        return try {
            outFile = saf.createOutputFile("reframed_${ratioLabel.substringBefore(' ').replace(':', 'x')}.mp4")
            val presentation = Presentation.createForAspectRatio(ratio, layoutMode)
            val edited = EditedMediaItem.Builder(MediaItem.fromUri(Uri.parse(uri)))
                .setEffects(Effects(emptyList(), listOf(presentation)))
                .build()
            onProgress(0.35f, "Reframing video…")
            runMedia3VideoExport(context, edited, outFile, MimeTypes.VIDEO_H264)
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(outFile.absolutePath, outFile.name, "video/mp4", outFile.length())),
                stats = listOf(StatItem("Aspect", ratioLabel.substringBefore(' '))),
                message = "Converted aspect ratio to ${ratioLabel.substringBefore(' ')}"
            )
        } catch (ce: CancellationException) {
            outFile?.delete(); throw ce
        } catch (e: Exception) {
            outFile?.delete()
            ToolExecutionResult.Error("Aspect ratio conversion failed: ${e.message}")
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class VideoExtraToolsBindModule {
    @Binds @IntoMap @StringKey("video_gif_pro") abstract fun b8(t: VideoToGifConverterTool): ZeltonTool
    @Binds @IntoMap @StringKey("video_subtitle_extractor") abstract fun b9(t: VideoSubtitleExtractorTool): ZeltonTool
    @Binds @IntoMap @StringKey("video_frame_capture") abstract fun b10(t: VideoFrameCaptureTool): ZeltonTool
    @Binds @IntoMap @StringKey("video_aspect_ratio") abstract fun b11(t: VideoAspectRatioTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object VideoExtraDescriptorsModule {
    @Provides @IntoSet fun d8(): ToolDefinition = VideoDescriptors.videoGifPro
    @Provides @IntoSet fun d9(): ToolDefinition = VideoDescriptors.subtitleExtractor
    @Provides @IntoSet fun d10(): ToolDefinition = VideoDescriptors.frameCapture
    @Provides @IntoSet fun d11(): ToolDefinition = VideoDescriptors.aspectRatio
}
