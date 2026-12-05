package com.zelton.tools.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.zelton.core.io.SafFileHelper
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
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet
import dagger.multibindings.StringKey
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

object AudioDescriptors {
    val trim = ToolDefinition(
        id = "audio_trim",
        name = "Audio Trimmer",
        shortDescription = "Trim audio tracks to a precise start and end time locally",
        category = ToolCategory.AUDIO,
        tags = listOf("audio", "trim", "cut", "clip"),
        inputType = ToolInputType.AUDIO,
        outputType = ToolOutputType.AUDIO,
        popularRank = 23,
        supportedExtensions = listOf("mp3", "m4a", "aac", "wav", "ogg"),
        options = listOf(
            ToolOption.TextOption("startSec", "Start Time (seconds)", "0", "0"),
            ToolOption.TextOption("endSec", "End Time (seconds)", "15", "15")
        ),
        actionLabel = "Trim Audio"
    )

    val convert = ToolDefinition(
        id = "audio_convert",
        name = "Audio Converter",
        shortDescription = "Transcode audio into uncompressed 16-bit WAV or AAC/M4A on-device",
        category = ToolCategory.AUDIO,
        tags = listOf("audio", "convert", "wav", "m4a", "aac"),
        inputType = ToolInputType.AUDIO,
        outputType = ToolOutputType.AUDIO,
        popularRank = 24,
        supportedExtensions = listOf("mp3", "m4a", "aac", "wav", "ogg", "flac"),
        options = listOf(
            ToolOption.SelectOption("format", "Target Format", listOf("WAV (PCM)", "M4A (AAC)"), "WAV (PCM)")
        ),
        actionLabel = "Convert Audio"
    )

    val metadata = ToolDefinition(
        id = "audio_metadata",
        name = "Audio Metadata Viewer",
        shortDescription = "Inspect audio duration, bitrate, sample rate, codec and ID3 tags",
        category = ToolCategory.AUDIO,
        tags = listOf("audio", "metadata", "id3", "info"),
        inputType = ToolInputType.AUDIO,
        outputType = ToolOutputType.TEXT,
        popularRank = 25,
        supportedExtensions = listOf("mp3", "m4a", "aac", "wav", "ogg", "flac"),
        actionLabel = "Inspect Audio"
    )

    val speed = ToolDefinition(
        id = "audio_speed",
        name = "Audio Speed Adjustment",
        shortDescription = "Change audio playback speed (0.5× to 2.0×) using Media3 Sonic DSP",
        category = ToolCategory.AUDIO,
        tags = listOf("audio", "speed", "tempo"),
        inputType = ToolInputType.AUDIO,
        outputType = ToolOutputType.AUDIO,
        popularRank = 38,
        supportedExtensions = listOf("mp3", "m4a", "aac", "wav"),
        options = listOf(
            ToolOption.SliderOption("speed", "Speed Multiplier", 0.5f, 2.0f, 0.1f, 1.2f, "×")
        ),
        actionLabel = "Adjust Speed"
    )

    val volume = ToolDefinition(
        id = "audio_volume",
        name = "Audio Volume Adjustment",
        shortDescription = "Boost or attenuate audio gain (25% to 300%) and export WAV",
        category = ToolCategory.AUDIO,
        tags = listOf("audio", "volume", "gain", "loudness"),
        inputType = ToolInputType.AUDIO,
        outputType = ToolOutputType.AUDIO,
        popularRank = 40,
        supportedExtensions = listOf("mp3", "m4a", "aac", "wav", "ogg"),
        options = listOf(
            ToolOption.SliderOption("gainPct", "Volume Gain", 25f, 300f, 25f, 150f, "%")
        ),
        actionLabel = "Adjust Volume"
    )

    val waveform = ToolDefinition(
        id = "audio_waveform",
        name = "Audio Waveform Viewer",
        shortDescription = "Decode audio samples and render a high-contrast waveform PNG",
        category = ToolCategory.AUDIO,
        tags = listOf("audio", "waveform", "visualize"),
        inputType = ToolInputType.AUDIO,
        outputType = ToolOutputType.IMAGE,
        popularRank = 37,
        supportedExtensions = listOf("mp3", "m4a", "aac", "wav", "ogg"),
        actionLabel = "Render Waveform"
    )

    val all = listOf(trim, convert, metadata, speed, volume, waveform)
}

object AudioPcmEngine {
    data class PcmData(val samples: ShortArray, val sampleRate: Int, val channels: Int)

    fun decodeToPcm(context: Context, uriString: String): PcmData {
        val extractor = MediaExtractor()
        extractor.setDataSource(context, Uri.parse(uriString), null)
        var trackIndex = -1
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val f = extractor.getTrackFormat(i)
            val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/")) {
                trackIndex = i
                format = f
                break
            }
        }
        if (trackIndex < 0 || format == null) {
            extractor.release()
            throw IllegalArgumentException("No audio track found in file")
        }
        extractor.selectTrack(trackIndex)
        val mime = format.getString(MediaFormat.KEY_MIME)!!
        val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        val channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

        val codec = MediaCodec.createDecoderByType(mime)
        codec.configure(format, null, null, 0)
        codec.start()

        val pcmBytes = ByteArrayOutputStream()
        val info = MediaCodec.BufferInfo()
        var sawInputEos = false
        var sawOutputEos = false

        try {
            while (!sawOutputEos) {
                if (!sawInputEos) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(buf, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEos = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)!!
                    if (info.size > 0) {
                        val chunk = ByteArray(info.size)
                        outBuf.position(info.offset)
                        outBuf.get(chunk)
                        pcmBytes.write(chunk)
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                        sawOutputEos = true
                    }
                }
            }
        } finally {
            codec.stop()
            codec.release()
            extractor.release()
        }

        val raw = pcmBytes.toByteArray()
        val shorts = ShortArray(raw.size / 2)
        ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
        return PcmData(shorts, sampleRate, channels)
    }

    fun writeWav(samples: ShortArray, sampleRate: Int, channels: Int, outFile: File) {
        val dataBytes = samples.size * 2
        val byteRate = sampleRate * channels * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataBytes)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort((channels * 2).toShort())
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }.array()

        outFile.outputStream().use { out ->
            out.write(header)
            val dataBuf = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
            dataBuf.asShortBuffer().put(samples)
            out.write(dataBuf.array())
        }
    }
}

@OptIn(UnstableApi::class)
suspend fun runMedia3AudioExport(
    context: Context,
    editedMediaItem: EditedMediaItem,
    outputFile: File
) {
    suspendCancellableCoroutine { cont ->
        val mainHandler = Handler(Looper.getMainLooper())
        mainHandler.post {
            val transformer = Transformer.Builder(context)
                .addListener(object : Transformer.Listener {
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
                })
                .build()
            transformer.start(editedMediaItem, outputFile.absolutePath)
            cont.invokeOnCancellation {
                mainHandler.post { transformer.cancel() }
            }
        }
    }
}

class AudioTrimTool @Inject constructor(
    @ApplicationContext private val context: Context,
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = AudioDescriptors.trim

    @OptIn(UnstableApi::class)
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select an audio file")
        val startMs = ((request.optionString("startSec", "0").toDoubleOrNull() ?: 0.0) * 1000).toLong().coerceAtLeast(0L)
        val endMs = ((request.optionString("endSec", "15").toDoubleOrNull() ?: 15.0) * 1000).toLong()
        if (endMs <= startMs) return ToolExecutionResult.Error("End time must be greater than start time")

        val outFile = saf.createOutputFile("trimmed_audio.m4a")
        val mediaItem = MediaItem.Builder()
            .setUri(Uri.parse(uri))
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(startMs)
                    .setEndPositionMs(endMs)
                    .build()
            )
            .build()
        val edited = EditedMediaItem.Builder(mediaItem).build()
        return try {
            onProgress(0.4f, "Trimming audio…")
            runMedia3AudioExport(context, edited, outFile)
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(outFile.absolutePath, outFile.name, "audio/mp4", outFile.length())),
                stats = listOf(StatItem("Clip", "${(endMs - startMs) / 1000.0}s")),
                message = "Trimmed audio saved"
            )
        } catch (e: Exception) {
            ToolExecutionResult.Error("Audio trim failed: ${e.message}")
        }
    }
}

class AudioConvertTool @Inject constructor(
    @ApplicationContext private val context: Context,
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = AudioDescriptors.convert

    @OptIn(UnstableApi::class)
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select an audio file")
        val format = request.optionString("format", "WAV (PCM)")
        return try {
            if (format.startsWith("WAV")) {
                onProgress(0.3f, "Decoding PCM samples…")
                val pcm = AudioPcmEngine.decodeToPcm(context, uri)
                val out = saf.createOutputFile("converted.wav")
                AudioPcmEngine.writeWav(pcm.samples, pcm.sampleRate, pcm.channels, out)
                ToolExecutionResult.FileOutput(
                    files = listOf(GeneratedFile(out.absolutePath, out.name, "audio/wav", out.length())),
                    stats = listOf(StatItem("Sample Rate", "${pcm.sampleRate} Hz"), StatItem("Channels", pcm.channels.toString())),
                    message = "Converted to WAV"
                )
            } else {
                onProgress(0.3f, "Transcoding to M4A…")
                val out = saf.createOutputFile("converted.m4a")
                val edited = EditedMediaItem.Builder(MediaItem.fromUri(Uri.parse(uri))).build()
                runMedia3AudioExport(context, edited, out)
                ToolExecutionResult.FileOutput(
                    files = listOf(GeneratedFile(out.absolutePath, out.name, "audio/mp4", out.length())),
                    message = "Converted to M4A"
                )
            }
        } catch (e: Exception) {
            ToolExecutionResult.Error("Audio conversion failed: ${e.message}")
        }
    }
}

class AudioMetadataTool @Inject constructor(
    @ApplicationContext private val context: Context
) : ZeltonTool {
    override val definition = AudioDescriptors.metadata
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select an audio file")
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(context, Uri.parse(uri))
            val durationMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val bitrate = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull()
            val sampleRate = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
            val title = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: "-"
            val artist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: "-"
            val album = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM) ?: "-"
            val mime = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE) ?: "-"
            val durStr = String.format(Locale.US, "%.2f s", durationMs / 1000.0)
            val report = buildString {
                appendLine("Duration: $durStr")
                appendLine("MIME: $mime")
                appendLine("Bitrate: ${bitrate?.let { "${it / 1000} kbps" } ?: "-"}")
                appendLine("Sample Rate: ${sampleRate?.let { "$it Hz" } ?: "-"}")
                appendLine("Title: $title")
                appendLine("Artist: $artist")
                append("Album: $album")
            }
            ToolExecutionResult.TextOutput(
                text = report,
                stats = listOf(StatItem("Duration", durStr), StatItem("Bitrate", bitrate?.let { "${it / 1000} kbps" } ?: "-"))
            )
        } catch (e: Exception) {
            ToolExecutionResult.Error("Cannot read audio metadata: ${e.message}")
        } finally {
            mmr.release()
        }
    }
}

class AudioSpeedTool @Inject constructor(
    @ApplicationContext private val context: Context,
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = AudioDescriptors.speed

    @OptIn(UnstableApi::class)
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select an audio file")
        val speed = request.optionFloat("speed", 1.2f).coerceIn(0.5f, 2.0f)
        val out = saf.createOutputFile("speed_${String.format(Locale.US, "%.1f", speed)}x.m4a")
        val sonic = SonicAudioProcessor().apply { setSpeed(speed) }
        val edited = EditedMediaItem.Builder(MediaItem.fromUri(Uri.parse(uri)))
            .setEffects(Effects(listOf(sonic), emptyList()))
            .build()
        return try {
            onProgress(0.4f, "Applying ${speed}× speed…")
            runMedia3AudioExport(context, edited, out)
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(out.absolutePath, out.name, "audio/mp4", out.length())),
                stats = listOf(StatItem("Speed", "${String.format(Locale.US, "%.1f", speed)}×")),
                message = "Speed adjusted to ${String.format(Locale.US, "%.1f", speed)}×"
            )
        } catch (e: Exception) {
            ToolExecutionResult.Error("Speed adjustment failed: ${e.message}")
        }
    }
}

class AudioVolumeTool @Inject constructor(
    @ApplicationContext private val context: Context,
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = AudioDescriptors.volume
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select an audio file")
        val gain = request.optionFloat("gainPct", 150f) / 100f
        return try {
            onProgress(0.3f, "Adjusting PCM gain…")
            val pcm = AudioPcmEngine.decodeToPcm(context, uri)
            val scaled = ShortArray(pcm.samples.size) { i ->
                (pcm.samples[i] * gain).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            val out = saf.createOutputFile("volume_adjusted.wav")
            AudioPcmEngine.writeWav(scaled, pcm.sampleRate, pcm.channels, out)
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(out.absolutePath, out.name, "audio/wav", out.length())),
                stats = listOf(StatItem("Gain", "${(gain * 100).roundToInt()}%")),
                message = "Volume adjusted (${(gain * 100).roundToInt()}%)"
            )
        } catch (e: Exception) {
            ToolExecutionResult.Error("Volume adjustment failed: ${e.message}")
        }
    }
}

class AudioWaveformTool @Inject constructor(
    @ApplicationContext private val context: Context,
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = AudioDescriptors.waveform
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select an audio file")
        return try {
            onProgress(0.3f, "Sampling audio waveform…")
            val pcm = AudioPcmEngine.decodeToPcm(context, uri)
            val w = 1200
            val h = 360
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.parseColor("#0B0D12"))
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), 0f,
                    Color.parseColor("#7C5CFF"), Color.parseColor("#38BDF8"),
                    Shader.TileMode.CLAMP
                )
                strokeWidth = 3f
            }
            val total = pcm.samples.size.coerceAtLeast(1)
            val bars = 240
            val step = max(1, total / bars)
            val barSpacing = w.toFloat() / bars
            val midY = h / 2f
            for (b in 0 until bars) {
                val start = b * step
                val end = minOf(total, start + step)
                var peak = 0
                for (i in start until end) {
                    val v = abs(pcm.samples[i].toInt())
                    if (v > peak) peak = v
                }
                val amp = (peak / 32768f) * (h * 0.42f)
                val x = b * barSpacing + barSpacing / 2f
                canvas.drawLine(x, midY - amp.coerceAtLeast(2f), x, midY + amp.coerceAtLeast(2f), paint)
            }
            val out = saf.createOutputFile("waveform.png")
            out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bmp.recycle()
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(out.absolutePath, out.name, "image/png", out.length())),
                stats = listOf(StatItem("Sample Rate", "${pcm.sampleRate} Hz")),
                message = "Waveform rendered"
            )
        } catch (e: Exception) {
            ToolExecutionResult.Error("Waveform failed: ${e.message}")
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class AudioToolsBindModule {
    @Binds @IntoMap @StringKey("audio_trim") abstract fun b1(t: AudioTrimTool): ZeltonTool
    @Binds @IntoMap @StringKey("audio_convert") abstract fun b2(t: AudioConvertTool): ZeltonTool
    @Binds @IntoMap @StringKey("audio_metadata") abstract fun b3(t: AudioMetadataTool): ZeltonTool
    @Binds @IntoMap @StringKey("audio_speed") abstract fun b4(t: AudioSpeedTool): ZeltonTool
    @Binds @IntoMap @StringKey("audio_volume") abstract fun b5(t: AudioVolumeTool): ZeltonTool
    @Binds @IntoMap @StringKey("audio_waveform") abstract fun b6(t: AudioWaveformTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object AudioDescriptorsModule {
    @Provides @IntoSet fun d1(): ToolDefinition = AudioDescriptors.trim
    @Provides @IntoSet fun d2(): ToolDefinition = AudioDescriptors.convert
    @Provides @IntoSet fun d3(): ToolDefinition = AudioDescriptors.metadata
    @Provides @IntoSet fun d4(): ToolDefinition = AudioDescriptors.speed
    @Provides @IntoSet fun d5(): ToolDefinition = AudioDescriptors.volume
    @Provides @IntoSet fun d6(): ToolDefinition = AudioDescriptors.waveform
}
