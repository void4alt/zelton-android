package com.zelton.tools.video

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.zelton.core.io.SafFileHelper
import com.zelton.core.media.CaptionBoxRenderer
import com.zelton.core.media.GifCodec as CoreGifCodec
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.StatItem
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ToolInputType
import com.zelton.domain.model.ToolOption
import com.zelton.domain.model.ToolOutputType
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
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object VideoDescriptors {
    val compress = ToolDefinition(
        id = "video_compress",
        name = "Video Compressor",
        shortDescription = "Downscale and re-encode video using Media3 Transformer",
        category = ToolCategory.VIDEO,
        tags = listOf("video", "compress", "resize", "mp4"),
        inputType = ToolInputType.VIDEO,
        outputType = ToolOutputType.VIDEO,
        popularRank = 16,
        specialUiKey = "media_studio_pro",
        supportedExtensions = listOf("mp4", "mov", "mkv", "webm"),
        options = listOf(
            ToolOption.SelectOption("height", "Target Resolution", listOf("480p", "720p", "1080p"), "720p")
        ),
        actionLabel = "Compress Video"
    )

    val trim = ToolDefinition(
        id = "video_trim",
        name = "Video Trimmer",
        shortDescription = "Trim video clips between start and end seconds locally",
        category = ToolCategory.VIDEO,
        tags = listOf("video", "trim", "cut"),
        inputType = ToolInputType.VIDEO,
        outputType = ToolOutputType.VIDEO,
        popularRank = 21,
        specialUiKey = "media_trim_studio",
        supportedExtensions = listOf("mp4", "mov", "mkv", "webm"),
        options = listOf(
            ToolOption.TextOption("startSec", "Start (seconds)", "0", "0"),
            ToolOption.TextOption("endSec", "End (seconds)", "10", "10")
        ),
        actionLabel = "Trim Video"
    )

    val convert = ToolDefinition(
        id = "video_convert",
        name = "Video Converter",
        shortDescription = "Transcode video to standard MP4 (H.264 / H.265)",
        category = ToolCategory.VIDEO,
        tags = listOf("video", "convert", "mp4", "h264", "hevc"),
        inputType = ToolInputType.VIDEO,
        outputType = ToolOutputType.VIDEO,
        popularRank = 27,
        specialUiKey = "media_studio_pro",
        supportedExtensions = listOf("mp4", "mov", "mkv", "webm", "3gp"),
        options = listOf(
            ToolOption.SelectOption("codec", "Video Codec", listOf("H.264 (Compatible)", "H.265 (HEVC)"), "H.264 (Compatible)")
        ),
        actionLabel = "Convert Video"
    )

    val metadata = ToolDefinition(
        id = "video_metadata",
        name = "Video Metadata Viewer",
        shortDescription = "Inspect resolution, duration, bitrate, rotation and tracks",
        category = ToolCategory.VIDEO,
        tags = listOf("video", "metadata", "info"),
        inputType = ToolInputType.VIDEO,
        outputType = ToolOutputType.TEXT,
        popularRank = 25,
        specialUiKey = "media_studio_pro",
        supportedExtensions = listOf("mp4", "mov", "mkv", "webm"),
        actionLabel = "Inspect Video"
    )

    val thumbnail = ToolDefinition(
        id = "video_thumbnail",
        name = "Video Thumbnail Extractor",
        shortDescription = "Extract high-resolution PNG frames from any video timestamp",
        category = ToolCategory.VIDEO,
        tags = listOf("video", "thumbnail", "frame", "screenshot"),
        inputType = ToolInputType.VIDEO,
        outputType = ToolOutputType.MULTI_IMAGE,
        popularRank = 24,
        specialUiKey = "media_studio_pro",
        supportedExtensions = listOf("mp4", "mov", "mkv", "webm"),
        options = listOf(
            ToolOption.SliderOption("count", "Frames to Extract", 1f, 8f, 1f, 4f)
        ),
        actionLabel = "Extract Thumbnails"
    )

    val videoToGif = ToolDefinition(
        id = "video_to_gif",
        name = "Video to GIF",
        shortDescription = "Convert video clips to high-FPS animated GIFs with speed, boomerang & caption box",
        category = ToolCategory.VIDEO,
        tags = listOf("gif", "video", "animated", "boomerang", "caption", "meme"),
        inputType = ToolInputType.VIDEO,
        outputType = ToolOutputType.IMAGE,
        popularRank = 17,
        specialUiKey = "video_to_gif_studio",
        supportedExtensions = listOf("mp4", "mov", "webm"),
        options = listOf(
            ToolOption.TextOption("startSec", "Start (sec)", "0", "0"),
            ToolOption.TextOption("endSec", "End (sec, optional)", "3", ""),
            ToolOption.SliderOption("durationSec", "Duration (sec, if End blank)", 1f, 10f, 1f, 3f, " s"),
            ToolOption.SelectOption("speed", "Speed", listOf("0.5x", "1x", "1.5x", "2x"), "1x"),
            ToolOption.SliderOption("fps", "FPS", 4f, 15f, 1f, 10f, " fps"),
            ToolOption.SelectOption("widthPx", "GIF Width", listOf("240 px", "360 px", "480 px", "640 px"), "360 px"),
            ToolOption.SelectOption("loopMode", "Loop Mode", listOf("Infinite", "Play Once", "Boomerang"), "Infinite"),
            ToolOption.ToggleOption("dither", "Floyd-Steinberg Dithering", true),
            ToolOption.ToggleOption("captionEnabled", "Add Caption Box", false),
            ToolOption.TextOption("captionText", "Caption Text", "When the build passes", ""),
            ToolOption.SelectOption("captionPosition", "Caption Position", listOf("Top", "Bottom"), "Top"),
            ToolOption.SelectOption("captionTheme", "Caption Theme", listOf("White", "Dark"), "White"),
            ToolOption.SelectOption("captionSize", "Caption Size", listOf("Small", "Medium", "Large"), "Medium"),
            ToolOption.SelectOption("captionAlign", "Caption Alignment", listOf("Center", "Left"), "Center")
        ),
        actionLabel = "Create GIF"
    )

    val gifFrames = ToolDefinition(
        id = "gif_frames",
        name = "GIF Frame Extractor",
        shortDescription = "Decode an animated GIF into individual PNG frames",
        category = ToolCategory.VIDEO,
        tags = listOf("gif", "frames", "extract", "png"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.MULTI_IMAGE,
        popularRank = 35,
        specialUiKey = "media_studio_pro",
        supportedExtensions = listOf("gif"),
        actionLabel = "Extract GIF Frames"
    )

    val subtitleExtractor = ToolDefinition(
        id = "video_subtitle_extractor",
        name = "Video Subtitle Extractor",
        shortDescription = "Extract embedded timed-text / SRT / WebVTT subtitle tracks from video",
        category = ToolCategory.VIDEO,
        tags = listOf("video", "subtitle", "srt", "vtt", "captions"),
        inputType = ToolInputType.VIDEO,
        outputType = ToolOutputType.TEXT,
        popularRank = 32,
        addedOrder = 182,
        specialUiKey = "media_studio_pro",
        supportedExtensions = listOf("mp4", "mkv", "mov", "webm"),
        options = listOf(
            ToolOption.SelectOption("format", "Output Format", listOf("SRT", "WebVTT"), "SRT")
        ),
        actionLabel = "Extract Subtitles"
    )

    val frameCapture = ToolDefinition(
        id = "video_frame_capture",
        name = "Video Frame Capture",
        shortDescription = "Capture full-resolution PNG stills at exact second timestamps",
        category = ToolCategory.VIDEO,
        tags = listOf("video", "frame", "capture", "screenshot", "timestamp"),
        inputType = ToolInputType.VIDEO,
        outputType = ToolOutputType.MULTI_IMAGE,
        popularRank = 23,
        addedOrder = 183,
        specialUiKey = "media_studio_pro",
        supportedExtensions = listOf("mp4", "mov", "mkv", "webm"),
        options = listOf(
            ToolOption.TextOption("timestamps", "Timestamps in seconds (comma-separated)", "0.2, 0.8, 1.5", "0.2, 0.8")
        ),
        actionLabel = "Capture Frames"
    )

    val aspectRatio = ToolDefinition(
        id = "video_aspect_ratio",
        name = "Video Aspect Ratio Converter",
        shortDescription = "Reframe videos for 16:9, 9:16 Reels/Shorts, 1:1 Square or 4:5 Portrait",
        category = ToolCategory.VIDEO,
        tags = listOf("video", "aspect ratio", "reels", "shorts", "16:9", "9:16"),
        inputType = ToolInputType.VIDEO,
        outputType = ToolOutputType.VIDEO,
        popularRank = 19,
        addedOrder = 184,
        specialUiKey = "media_studio_pro",
        supportedExtensions = listOf("mp4", "mov", "mkv", "webm"),
        options = listOf(
            ToolOption.SelectOption("ratio", "Target Aspect Ratio", listOf("9:16 Vertical (Shorts/Reels)", "16:9 Landscape", "1:1 Square", "4:5 Portrait"), "9:16 Vertical (Shorts/Reels)"),
            ToolOption.SelectOption("layout", "Framing", listOf("Fit (Letterbox)", "Center Crop (Fill)"), "Fit (Letterbox)")
        ),
        actionLabel = "Convert Aspect Ratio"
    )

    val all = listOf(
        compress, trim, convert, metadata, thumbnail, videoToGif, gifFrames,
        subtitleExtractor, frameCapture, aspectRatio
    )
}

@OptIn(UnstableApi::class)
suspend fun runMedia3VideoExport(
    context: Context,
    editedMediaItem: EditedMediaItem,
    outputFile: File,
    videoMimeType: String? = null
) {
    suspendCancellableCoroutine { cont ->
        val mainHandler = Handler(Looper.getMainLooper())
        mainHandler.post {
            if (!cont.isActive) return@post
            try {
                val builder = Transformer.Builder(context)
                if (videoMimeType != null) {
                    builder.setVideoMimeType(videoMimeType)
                }
                val transformer = builder.addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (cont.isActive) cont.resume(Unit)
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        if (cont.isActive) cont.resumeWithException(exportException)
                    }
                }).build()
                transformer.start(editedMediaItem, outputFile.absolutePath)
                cont.invokeOnCancellation { mainHandler.post { runCatching { transformer.cancel() } } }
            } catch (ce: CancellationException) {
                if (cont.isActive) cont.cancel(ce)
            } catch (t: Throwable) {
                if (cont.isActive) cont.resumeWithException(t)
            }
        }
    }
}

class VideoCompressTool @Inject constructor(
    @ApplicationContext private val context: Context,
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = VideoDescriptors.compress

    @OptIn(UnstableApi::class)
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a video file")
        val targetHeight = when (request.optionString("height", "720p")) {
            "480p" -> 480
            "1080p" -> 1080
            else -> 720
        }
        var outFile: File? = null
        return try {
            val origSize = saf.inspectUri(uri).sizeBytes
            outFile = saf.createOutputFile("compressed_${targetHeight}p.mp4")
            val edited = EditedMediaItem.Builder(MediaItem.fromUri(Uri.parse(uri)))
                .setEffects(Effects(emptyList(), listOf(Presentation.createForHeight(targetHeight))))
                .build()
            onProgress(0.3f, "Compressing to ${targetHeight}p…")
            runMedia3VideoExport(context, edited, outFile, MimeTypes.VIDEO_H264)
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(outFile.absolutePath, outFile.name, "video/mp4", outFile.length())),
                stats = listOf(
                    StatItem("Original", SafFileHelper.formatBytes(origSize)),
                    StatItem("Output", SafFileHelper.formatBytes(outFile.length()))
                ),
                message = "Compressed to ${targetHeight}p MP4"
            )
        } catch (ce: CancellationException) {
            outFile?.delete()
            throw ce
        } catch (e: Exception) {
            outFile?.delete()
            ToolExecutionResult.Error("Video compression failed: ${e.message}")
        }
    }
}

class VideoTrimTool @Inject constructor(
    @ApplicationContext private val context: Context,
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = VideoDescriptors.trim

    @OptIn(UnstableApi::class)
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a video file")
        val startSec = request.optionString("startSec", "0").trim().toDoubleOrNull()
            ?.takeIf { it.isFinite() && it >= 0.0 }
            ?: return ToolExecutionResult.Error("Enter a valid non-negative start time in seconds")
        val endSec = request.optionString("endSec", "10").trim().toDoubleOrNull()
            ?.takeIf { it.isFinite() && it >= 0.0 }
            ?: return ToolExecutionResult.Error("Enter a valid non-negative end time in seconds")
        if (endSec <= startSec) return ToolExecutionResult.Error("End time must be after start time")
        val startMsD = startSec * 1000.0
        val endMsD = endSec * 1000.0
        if (!startMsD.isFinite() || !endMsD.isFinite() || endMsD > Long.MAX_VALUE.toDouble()) {
            return ToolExecutionResult.Error("Time range is out of supported bounds")
        }
        val startMs = startMsD.toLong()
        val endMs = endMsD.toLong()
        if (endMs <= startMs) return ToolExecutionResult.Error("End time must be after start time")

        val outFile = saf.createOutputFile("trimmed_video.mp4")
        val item = MediaItem.Builder()
            .setUri(Uri.parse(uri))
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(startMs)
                    .setEndPositionMs(endMs)
                    .build()
            )
            .build()
        val edited = EditedMediaItem.Builder(item).build()
        return try {
            onProgress(0.35f, "Trimming video…")
            runMedia3VideoExport(context, edited, outFile)
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(outFile.absolutePath, outFile.name, "video/mp4", outFile.length())),
                stats = listOf(StatItem("Duration", "${(endMs - startMs) / 1000.0}s")),
                message = "Video trimmed"
            )
        } catch (ce: CancellationException) {
            outFile.delete()
            throw ce
        } catch (e: Exception) {
            outFile.delete()
            ToolExecutionResult.Error("Trim failed: ${e.message}")
        }
    }
}

class VideoConvertTool @Inject constructor(
    @ApplicationContext private val context: Context,
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = VideoDescriptors.convert

    @OptIn(UnstableApi::class)
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a video file")
        val codecChoice = request.optionString("codec", "H.264 (Compatible)")
        val mime = if (codecChoice.contains("265")) MimeTypes.VIDEO_H265 else MimeTypes.VIDEO_H264
        val outFile = saf.createOutputFile("converted.mp4")
        val edited = EditedMediaItem.Builder(MediaItem.fromUri(Uri.parse(uri))).build()
        return try {
            onProgress(0.35f, "Transcoding video…")
            runMedia3VideoExport(context, edited, outFile, mime)
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(outFile.absolutePath, outFile.name, "video/mp4", outFile.length())),
                message = "Converted to MP4 ($codecChoice)"
            )
        } catch (ce: CancellationException) {
            outFile.delete()
            throw ce
        } catch (e: Exception) {
            outFile.delete()
            ToolExecutionResult.Error("Conversion failed: ${e.message}")
        }
    }
}

class VideoMetadataTool @Inject constructor(
    @ApplicationContext private val context: Context
) : ZeltonTool {
    override val definition = VideoDescriptors.metadata
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a video file")
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(context, Uri.parse(uri))
            val rawW = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            val rawH = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            val rawDur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val rawMime = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
            if (rawW == null && rawH == null && rawDur == null && rawMime == null) {
                return ToolExecutionResult.Error("Cannot read video metadata from file")
            }
            val w = rawW ?: "-"
            val h = rawH ?: "-"
            val durMs = rawDur?.toLongOrNull() ?: 0L
            val bitrate = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull()
            val rot = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION) ?: "0"
            val mime = rawMime ?: "-"
            val hasAudio = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) ?: "-"
            val durStr = String.format(Locale.US, "%.2f s", durMs / 1000.0)
            val report = buildString {
                appendLine("Resolution: ${w}×${h}")
                appendLine("Duration: $durStr")
                appendLine("MIME: $mime")
                appendLine("Bitrate: ${bitrate?.let { "${it / 1000} kbps" } ?: "-"}")
                appendLine("Rotation: ${rot}°")
                append("Has Audio: $hasAudio")
            }
            ToolExecutionResult.TextOutput(
                text = report,
                stats = listOf(StatItem("Resolution", "${w}×${h}"), StatItem("Duration", durStr))
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            ToolExecutionResult.Error("Cannot read video metadata: ${e.message}")
        } finally {
            runCatching { mmr.release() }
        }
    }
}

class VideoThumbnailTool @Inject constructor(
    @ApplicationContext private val context: Context,
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = VideoDescriptors.thumbnail
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a video file")
        val count = request.optionInt("count", 4).coerceIn(1, 12)
        val mmr = MediaMetadataRetriever()
        val files = mutableListOf<GeneratedFile>()
        return try {
            mmr.setDataSource(context, Uri.parse(uri))
            val durMs = (mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 1000L).coerceAtLeast(100L)
            for (i in 0 until count) {
                onProgress((i + 1f) / count, "Extracting frame ${i + 1}/$count…")
                val timeUs = ((durMs * (i + 0.5)) / count * 1000.0).toLong()
                val frame = mmr.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (frame != null) {
                    try {
                        files.add(ImageEngine.saveBitmap(saf, frame, "thumb_${i + 1}", "PNG", 100))
                    } finally {
                        if (!frame.isRecycled) frame.recycle()
                    }
                }
            }
            if (files.isEmpty()) ToolExecutionResult.Error("Could not decode any video frames")
            else ToolExecutionResult.FileOutput(files, message = "Extracted ${files.size} frame(s)")
        } catch (ce: CancellationException) {
            files.forEach { File(it.filePath).delete() }
            throw ce
        } catch (e: Exception) {
            files.forEach { File(it.filePath).delete() }
            ToolExecutionResult.Error("Thumbnail extraction failed: ${e.message}")
        } finally {
            runCatching { mmr.release() }
        }
    }
}

class VideoToGifTool @Inject constructor(
    @ApplicationContext private val context: Context,
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = VideoDescriptors.videoToGif
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a video file")
        val startSec = request.optionString("startSec", "0").trim().toDoubleOrNull()
            ?.takeIf { it.isFinite() && it >= 0.0 }
            ?: return ToolExecutionResult.Error("Enter a valid non-negative start time in seconds")
        val startUsD = startSec * 1_000_000.0
        if (!startUsD.isFinite() || startUsD > Long.MAX_VALUE.toDouble()) {
            return ToolExecutionResult.Error("Start time is out of supported bounds")
        }
        val endRaw = request.optionString("endSec", "").trim()
        val clipDurationSec = if (endRaw.isNotEmpty()) {
            val endSec = endRaw.toDoubleOrNull()?.takeIf { it.isFinite() && it > startSec }
                ?: return ToolExecutionResult.Error("End time must be greater than start time")
            (endSec - startSec).coerceIn(0.2, 20.0)
        } else {
            request.optionInt("durationSec", 3).coerceIn(1, 12).toDouble()
        }
        val speedFactor = when (request.optionString("speed", "1x").trim()) {
            "0.5x" -> 0.5
            "1.5x" -> 1.5
            "2x" -> 2.0
            else -> 1.0
        }
        val fps = request.optionInt("fps", 10).coerceIn(2, 15)
        val targetW = request.optionString("widthPx", "360 px").substringBefore(' ').toIntOrNull()?.coerceIn(160, 640) ?: 360
        val loopMode = request.optionString("loopMode", "Infinite")
        val dither = request.optionBoolean("dither", true)
        val captionEnabled = request.optionBoolean("captionEnabled", false)
        val captionText = request.optionString("captionText", "").trim()
        val captionPosition = request.optionString("captionPosition", "Top")
        val captionTheme = request.optionString("captionTheme", "White")
        val captionSize = request.optionString("captionSize", "Medium")
        val captionAlign = request.optionString("captionAlign", "Center")

        val outputDurationSec = (clipDurationSec / speedFactor).coerceIn(0.2, 20.0)
        val totalFrames = (outputDurationSec * fps).toInt().coerceIn(2, 72)

        val mmr = MediaMetadataRetriever()
        val frames = mutableListOf<Bitmap>()
        var out: File? = null
        return try {
            val baseName = runCatching { saf.inspectUri(uri).displayName }.getOrDefault("video")
                .substringBeforeLast('.')
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .ifBlank { "video" }

            mmr.setDataSource(context, Uri.parse(uri))
            val clipDurationUs = (clipDurationSec * 1_000_000.0).toLong()
            val startUs = startUsD.toLong()
            for (i in 0 until totalFrames) {
                onProgress((i + 1f) / totalFrames, "Sampling frame ${i + 1}/$totalFrames…")
                val sampleUs = startUs + ((i.toDouble() / totalFrames) * clipDurationUs).toLong()
                val raw = mmr.getFrameAtTime(sampleUs, MediaMetadataRetriever.OPTION_CLOSEST)
                if (raw != null) {
                    if (raw.width <= 0 || raw.height <= 0) {
                        raw.recycle()
                        continue
                    }
                    val targetH = ((targetW.toDouble() / raw.width) * raw.height).toInt().coerceAtLeast(1)
                    val scaled = Bitmap.createScaledBitmap(raw, targetW, targetH, true)
                    if (scaled !== raw) raw.recycle()
                    val finalFrame = if (captionEnabled && captionText.isNotEmpty()) {
                        val captioned = CaptionBoxRenderer.applyCaptionBar(
                            bitmap = scaled,
                            text = captionText,
                            position = captionPosition,
                            theme = captionTheme,
                            fontSize = captionSize,
                            align = captionAlign
                        )
                        if (captioned !== scaled) scaled.recycle()
                        captioned
                    } else {
                        scaled
                    }
                    frames.add(finalFrame)
                }
            }
            if (frames.isEmpty()) return ToolExecutionResult.Error("No frames decoded from video")

            val encodeFrames = if (loopMode.equals("Boomerang", ignoreCase = true)) {
                CoreGifCodec.buildBoomerangFrames(frames)
            } else {
                frames
            }
            val loopCount = if (loopMode.equals("Play Once", ignoreCase = true)) 1 else 0
            out = saf.createOutputFile("${baseName}_gif.gif")
            out.outputStream().use {
                CoreGifCodec.encodeAnimatedGif(
                    frames = encodeFrames,
                    delayCentiseconds = (100 / fps).coerceIn(2, 500),
                    out = it,
                    dither = dither,
                    loopCount = loopCount
                )
            }
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(out.absolutePath, out.name, "image/gif", out.length())),
                stats = listOf(
                    StatItem("Frames", encodeFrames.size.toString()),
                    StatItem("Width", "${targetW}px"),
                    StatItem("Loop", loopMode)
                ),
                message = "Created ${encodeFrames.size}-frame GIF (${out.name})"
            )
        } catch (ce: CancellationException) {
            out?.delete()
            throw ce
        } catch (e: Exception) {
            out?.delete()
            ToolExecutionResult.Error("GIF creation failed: ${e.message}")
        } finally {
            frames.forEach { if (!it.isRecycled) it.recycle() }
            runCatching { mmr.release() }
        }
    }
}

class GifFrameExtractorTool @Inject constructor(
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = VideoDescriptors.gifFrames
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a GIF file")
        val frames = try {
            val bytes = saf.readBytes(uri, maxBytes = 24L * 1024L * 1024L)
            GifCodec.decodeGifFrames(bytes)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: OutOfMemoryError) {
            return ToolExecutionResult.Error("GIF is too large to decode into memory")
        } catch (e: Exception) {
            return ToolExecutionResult.Error("GIF decode error: ${e.message}")
        }
        if (frames.isEmpty()) return ToolExecutionResult.Error("No frames found in GIF")
        val outFiles = mutableListOf<GeneratedFile>()
        return try {
            frames.forEachIndexed { idx, bmp ->
                outFiles.add(ImageEngine.saveBitmap(saf, bmp, "gif_frame_${idx + 1}", "PNG", 100))
            }
            ToolExecutionResult.FileOutput(
                files = outFiles,
                stats = listOf(StatItem("Frames", outFiles.size.toString())),
                message = "Extracted ${outFiles.size} GIF frame(s)"
            )
        } catch (ce: CancellationException) {
            outFiles.forEach { File(it.filePath).delete() }
            throw ce
        } catch (_: OutOfMemoryError) {
            outFiles.forEach { File(it.filePath).delete() }
            ToolExecutionResult.Error("GIF is too large to decode into memory")
        } catch (e: Exception) {
            outFiles.forEach { File(it.filePath).delete() }
            ToolExecutionResult.Error("GIF frame export failed: ${e.message}")
        } finally {
            frames.forEach { if (!it.isRecycled) it.recycle() }
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class VideoToolsBindModule {
    @Binds @IntoMap @StringKey("video_compress") abstract fun b1(t: VideoCompressTool): ZeltonTool
    @Binds @IntoMap @StringKey("video_trim") abstract fun b2(t: VideoTrimTool): ZeltonTool
    @Binds @IntoMap @StringKey("video_convert") abstract fun b3(t: VideoConvertTool): ZeltonTool
    @Binds @IntoMap @StringKey("video_metadata") abstract fun b4(t: VideoMetadataTool): ZeltonTool
    @Binds @IntoMap @StringKey("video_thumbnail") abstract fun b5(t: VideoThumbnailTool): ZeltonTool
    @Binds @IntoMap @StringKey("video_to_gif") abstract fun b6(t: VideoToGifTool): ZeltonTool
    @Binds @IntoMap @StringKey("gif_frames") abstract fun b7(t: GifFrameExtractorTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object VideoDescriptorsModule {
    @Provides @IntoSet fun d1(): ToolDefinition = VideoDescriptors.compress
    @Provides @IntoSet fun d2(): ToolDefinition = VideoDescriptors.trim
    @Provides @IntoSet fun d3(): ToolDefinition = VideoDescriptors.convert
    @Provides @IntoSet fun d4(): ToolDefinition = VideoDescriptors.metadata
    @Provides @IntoSet fun d5(): ToolDefinition = VideoDescriptors.thumbnail
    @Provides @IntoSet fun d6(): ToolDefinition = VideoDescriptors.videoToGif
    @Provides @IntoSet fun d7(): ToolDefinition = VideoDescriptors.gifFrames
}
