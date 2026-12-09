package app.zelton.tools.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Movie
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.min

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
object VideoEngine {

    suspend fun export(
        context: Context,
        input: Uri,
        outputFile: File,
        startMs: Long? = null,
        endMs: Long? = null,
        scaleFactor: Float? = null,
        bitrate: Int? = null
    ): Result<File> = withContext(Dispatchers.Main) {
        if (outputFile.exists()) outputFile.delete()
        suspendCancellableCoroutine { cont ->
            val itemBuilder = MediaItem.Builder().setUri(input)
            if (startMs != null || endMs != null) {
                val clipping = MediaItem.ClippingConfiguration.Builder()
                if (startMs != null) clipping.setStartPositionMs(startMs)
                if (endMs != null) clipping.setEndPositionMs(endMs)
                itemBuilder.setClippingConfiguration(clipping.build())
            }
            val videoEffects = if (scaleFactor != null && scaleFactor != 1f) {
                listOf(ScaleAndRotateTransformation.Builder().setScale(scaleFactor, scaleFactor).build())
            } else emptyList()
            val edited = EditedMediaItem.Builder(itemBuilder.build())
                .setEffects(Effects(emptyList(), videoEffects))
                .build()
            var builder = Transformer.Builder(context)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
            if (bitrate != null) {
                builder = builder.setEncoderFactory(
                    DefaultEncoderFactory.Builder(context)
                        .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(bitrate).build())
                        .build()
                )
            }
            val transformer = builder
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (cont.isActive) cont.resume(Result.success(outputFile))
                    }

                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                        if (cont.isActive) cont.resume(Result.failure(exportException))
                    }
                })
                .build()
            try {
                transformer.start(edited, outputFile.absolutePath)
            } catch (e: Exception) {
                if (cont.isActive) cont.resume(Result.failure(e))
            }
            cont.invokeOnCancellation {
                transformer.cancel()
            }
        }
    }

    fun metadata(context: Context, uri: Uri): List<Pair<String, String>> {
        val rows = mutableListOf<Pair<String, String>>()
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            fun add(key: Int, label: String) {
                retriever.extractMetadata(key)?.let { if (it.isNotBlank()) rows.add(label to it) }
            }
            add(MediaMetadataRetriever.METADATA_KEY_MIMETYPE, "MIME type")
            add(MediaMetadataRetriever.METADATA_KEY_DURATION, "Duration (ms)")
            add(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH, "Width")
            add(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT, "Height")
            add(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION, "Rotation")
            add(MediaMetadataRetriever.METADATA_KEY_BITRATE, "Bitrate (bps)")
            add(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE, "Frame rate")
            add(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO, "Has audio")
            add(MediaMetadataRetriever.METADATA_KEY_TITLE, "Title")
        } catch (e: Exception) {
            rows.add("Error" to (e.message ?: "Could not read metadata"))
        } finally {
            retriever.release()
        }
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/")) {
                    rows.add("Video codec" to mime)
                    if (format.containsKey(MediaFormat.KEY_WIDTH)) rows.add("Track width" to format.getInteger(MediaFormat.KEY_WIDTH).toString())
                    if (format.containsKey(MediaFormat.KEY_HEIGHT)) rows.add("Track height" to format.getInteger(MediaFormat.KEY_HEIGHT).toString())
                } else if (mime.startsWith("audio/")) {
                    rows.add("Audio codec" to mime)
                    if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) rows.add("Audio sample rate" to format.getInteger(MediaFormat.KEY_SAMPLE_RATE).toString() + " Hz")
                }
            }
        } catch (_: Exception) {
        } finally {
            extractor.release()
        }
        return rows
    }

    fun thumbnail(context: Context, uri: Uri, atMs: Long, maxWidth: Int = 1600): ByteArray {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val frame = retriever.getFrameAtTime(atMs * 1000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: error("Could not extract a frame at that position")
            val scaled = if (frame.width > maxWidth) {
                Bitmap.createScaledBitmap(frame, maxWidth, (frame.height.toDouble() * maxWidth / frame.width).toInt(), true)
            } else frame
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 92, out)
            if (scaled !== frame) scaled.recycle()
            frame.recycle()
            return out.toByteArray()
        } finally {
            retriever.release()
        }
    }

    fun makeGif(context: Context, uri: Uri, startMs: Long, endMs: Long, fps: Int, maxWidth: Int = 480): ByteArray {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val safeFps = fps.coerceIn(2, 15)
            val span = (endMs - startMs).coerceAtLeast(200)
            val frameCount = ((span / 1000.0) * safeFps).toInt().coerceIn(2, 100)
            val delay = (100.0 / safeFps).toInt().coerceAtLeast(2)
            val frames = mutableListOf<GifFrame>()
            for (i in 0 until frameCount) {
                val atMs = startMs + (span * i / frameCount)
                val bitmap = retriever.getFrameAtTime(atMs * 1000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: continue
                val width = min(bitmap.width, maxWidth)
                val height = (bitmap.height.toDouble() * width / bitmap.width).toInt().coerceAtLeast(1)
                val scaled = if (width != bitmap.width) Bitmap.createScaledBitmap(bitmap, width, height, true) else bitmap
                val pixels = IntArray(width * height)
                scaled.getPixels(pixels, 0, width, 0, 0, width, height)
                frames.add(GifFrame(pixels, width, height, delay))
                if (scaled !== bitmap) scaled.recycle()
                bitmap.recycle()
            }
            require(frames.isNotEmpty()) { "No frames could be extracted" }
            return GifEncoder.encode(frames)
        } finally {
            retriever.release()
        }
    }

    fun extractGifFrames(context: Context, uri: Uri, maxFrames: Int = 120): List<Pair<String, ByteArray>> {
        val movie = context.contentResolver.openInputStream(uri)?.use { Movie.decodeStream(it) }
            ?: error("Could not decode GIF")
        val duration = movie.duration().coerceAtLeast(100)
        val width = movie.width()
        val height = movie.height()
        require(width > 0 && height > 0) { "GIF has invalid dimensions" }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
        val step = max(50, duration / maxFrames)
        val frames = mutableListOf<Pair<String, ByteArray>>()
        var lastHash = Int.MIN_VALUE
        var time = 0
        while (time <= duration && frames.size < maxFrames) {
            canvas.drawColor(Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
            movie.setTime(time)
            movie.draw(canvas, 0f, 0f, paint)
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            val hash = pixels.contentHashCode()
            if (hash != lastHash) {
                lastHash = hash
                val out = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                frames.add("frame-${frames.size + 1}.png" to out.toByteArray())
            }
            time += step
        }
        bitmap.recycle()
        return frames
    }
}
