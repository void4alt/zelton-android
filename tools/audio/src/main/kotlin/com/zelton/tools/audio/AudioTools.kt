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
import com.zelton.core.io.WavWriter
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.coroutineContext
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
        specialUiKey = "media_trim_studio",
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
        specialUiKey = "media_studio_pro",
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
        specialUiKey = "media_studio_pro",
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
        specialUiKey = "media_studio_pro",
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
        specialUiKey = "media_studio_pro",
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
        specialUiKey = "media_studio_pro",
        supportedExtensions = listOf("mp3", "m4a", "aac", "wav", "ogg"),
        actionLabel = "Render Waveform"
    )

    val recorder = ToolDefinition(
        id = "audio_recorder",
        name = "Audio Recorder",
        shortDescription = "Record microphone audio locally with live amplitude waveform & WAV/M4A save",
        category = ToolCategory.AUDIO,
        tags = listOf("audio", "record", "mic", "voice", "wav"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.AUDIO,
        popularRank = 13,
        addedOrder = 177,
        specialUiKey = "audio_recorder",
        actionLabel = "Open Recorder",
        usageGuide = "Tap Record to capture microphone audio locally at 44.1 kHz 16-bit PCM, preview playback, and save as WAV or M4A."
    )

    val voiceExport = ToolDefinition(
        id = "audio_voice_export",
        name = "Voice Recorder Export",
        shortDescription = "Export voice memos to AAC (.m4a) or uncompressed PCM (.wav) cleanly",
        category = ToolCategory.AUDIO,
        tags = listOf("voice", "export", "m4a", "aac", "wav"),
        inputType = ToolInputType.AUDIO,
        outputType = ToolOutputType.AUDIO,
        popularRank = 29,
        addedOrder = 178,
        specialUiKey = "media_studio_pro",
        supportedExtensions = listOf("wav", "m4a", "aac", "mp3", "ogg"),
        options = listOf(
            ToolOption.SelectOption("format", "Native Export Format", listOf("M4A (AAC)", "WAV (16-bit PCM)"), "M4A (AAC)")
        ),
        actionLabel = "Export Voice",
        usageGuide = "Exports natively encoded M4A (AAC) or WAV (PCM) using Android's MediaCodec & Media3 Transformer."
    )

    val fade = ToolDefinition(
        id = "audio_fade",
        name = "Audio Fade In / Out",
        shortDescription = "Apply smooth fade-in and fade-out amplitude envelopes and export WAV",
        category = ToolCategory.AUDIO,
        tags = listOf("audio", "fade", "fade in", "fade out", "dsp"),
        inputType = ToolInputType.AUDIO,
        outputType = ToolOutputType.AUDIO,
        popularRank = 31,
        addedOrder = 179,
        specialUiKey = "media_studio_pro",
        supportedExtensions = listOf("mp3", "m4a", "aac", "wav", "ogg"),
        options = listOf(
            ToolOption.SliderOption("fadeInSec", "Fade In (sec)", 0f, 10f, 0.5f, 2f, " s"),
            ToolOption.SliderOption("fadeOutSec", "Fade Out (sec)", 0f, 10f, 0.5f, 2f, " s")
        ),
        actionLabel = "Apply Fade"
    )

    val silenceRemover = ToolDefinition(
        id = "audio_silence_remover",
        name = "Audio Silence Remover",
        shortDescription = "Detect and trim quiet pauses from lectures or voice recordings locally",
        category = ToolCategory.AUDIO,
        tags = listOf("audio", "silence", "trim", "lecture", "voice"),
        inputType = ToolInputType.AUDIO,
        outputType = ToolOutputType.AUDIO,
        popularRank = 22,
        addedOrder = 180,
        specialUiKey = "media_studio_pro",
        supportedExtensions = listOf("mp3", "m4a", "aac", "wav", "ogg"),
        options = listOf(
            ToolOption.SliderOption("thresholdDb", "Silence Threshold", -60f, -15f, 5f, -35f, " dB"),
            ToolOption.SliderOption("minSilenceMs", "Min Silence Span", 200f, 2000f, 100f, 400f, " ms")
        ),
        actionLabel = "Remove Silence"
    )

    val all = listOf(trim, convert, metadata, speed, volume, waveform, recorder, voiceExport, fade, silenceRemover)
}

object AudioPcmEngine {
    const val MAX_PCM_BYTES = 48 * 1024 * 1024
    private const val MAX_STALL_ITERATIONS = 500
    private const val MAX_DECODE_WALL_MS = 120_000L
    private const val WAV_STREAM_CHUNK_SHORTS = 4096

    data class PcmData(val samples: ShortArray, val sampleRate: Int, val channels: Int)

    private fun validateAudioFormat(format: MediaFormat): Pair<Int, Int> {
        if (!format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
            throw IllegalArgumentException("Audio format missing sample rate")
        }
        if (!format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
            throw IllegalArgumentException("Audio format missing channel count")
        }
        val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        val channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        if (sampleRate <= 0) {
            throw IllegalArgumentException("Invalid audio sample rate: $sampleRate")
        }
        if (channels !in 1..8) {
            throw IllegalArgumentException("Unsupported audio channel count: $channels")
        }
        return sampleRate to channels
    }

    fun decodeToPcm(
        context: Context,
        uriString: String,
        onCheckActive: () -> Unit = {}
    ): PcmData {
        var extractor: MediaExtractor? = null
        var codec: MediaCodec? = null
        val pcmBytes = ByteArrayOutputStream()
        var activeSampleRate: Int
        var activeChannels: Int

        try {
            extractor = MediaExtractor()
            extractor.setDataSource(context, Uri.parse(uriString), null)
            var trackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = if (f.containsKey(MediaFormat.KEY_MIME)) f.getString(MediaFormat.KEY_MIME).orEmpty() else ""
                if (mime.isNotBlank() && mime.startsWith("audio/")) {
                    trackIndex = i
                    format = f
                    break
                }
            }
            if (trackIndex < 0 || format == null) {
                throw IllegalArgumentException("No audio track found in file")
            }
            val mime = if (format.containsKey(MediaFormat.KEY_MIME)) format.getString(MediaFormat.KEY_MIME).orEmpty() else ""
            if (mime.isBlank()) {
                throw IllegalArgumentException("Audio track missing MIME type")
            }
            val (initialSampleRate, initialChannels) = validateAudioFormat(format)
            activeSampleRate = initialSampleRate
            activeChannels = initialChannels

            extractor.selectTrack(trackIndex)
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val info = MediaCodec.BufferInfo()
            var sawInputEos = false
            var sawOutputEos = false
            var stallIterations = 0
            val decodeStartMs = System.currentTimeMillis()

            while (!sawOutputEos) {
                onCheckActive()
                if (Thread.currentThread().isInterrupted) {
                    throw CancellationException("Audio decoding interrupted")
                }

                var madeProgress = false
                if (!sawInputEos) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx)
                            ?: throw IllegalStateException("Audio decoder returned null input buffer")
                        val sampleSize = extractor.readSampleData(buf, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEos = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                        madeProgress = true
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val newFormat = codec.outputFormat
                        if (newFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            val sr = newFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            if (sr <= 0) throw IllegalArgumentException("Invalid decoder output sample rate: $sr")
                            activeSampleRate = sr
                        }
                        if (newFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            val ch = newFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                            if (ch !in 1..8) throw IllegalArgumentException("Unsupported decoder output channel count: $ch")
                            activeChannels = ch
                        }
                        madeProgress = true
                    }
                    outIdx == MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED -> {
                        madeProgress = true
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            if (pcmBytes.size() + info.size > MAX_PCM_BYTES) {
                                throw IllegalArgumentException("Decoded PCM exceeds maximum limit of 48 MB")
                            }
                            val chunk = ByteArray(info.size)
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            outBuf.get(chunk)
                            pcmBytes.write(chunk)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            sawOutputEos = true
                        }
                        madeProgress = true
                    }
                }

                if (madeProgress) {
                    stallIterations = 0
                } else {
                    stallIterations++
                    if (stallIterations >= MAX_STALL_ITERATIONS || (System.currentTimeMillis() - decodeStartMs) > MAX_DECODE_WALL_MS) {
                        throw IllegalStateException("Audio decoder timed out without progress")
                    }
                }
            }
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor?.release() }
        }

        val raw = pcmBytes.toByteArray()
        val evenBytes = raw.size - (raw.size % 2)
        if (evenBytes <= 0) {
            throw IllegalArgumentException("Audio stream produced no PCM samples")
        }
        val shorts = ShortArray(evenBytes / 2)
        ByteBuffer.wrap(raw, 0, evenBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
        if (shorts.isEmpty()) {
            throw IllegalArgumentException("Audio stream produced no PCM samples")
        }
        return PcmData(shorts, activeSampleRate, activeChannels)
    }

    fun writeWav(samples: ShortArray, sampleRate: Int, channels: Int, outFile: File) =
        WavWriter.writeWav(samples, sampleRate, channels, outFile)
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
            if (!cont.isActive) return@post
            try {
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
                    mainHandler.post { runCatching { transformer.cancel() } }
                }
            } catch (ce: CancellationException) {
                if (cont.isActive) cont.cancel(ce)
            } catch (t: Throwable) {
                if (cont.isActive) cont.resumeWithException(t)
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
        val startSec = request.optionString("startSec", "0").trim().toDoubleOrNull()
            ?.takeIf { it.isFinite() && it >= 0.0 }
            ?: return ToolExecutionResult.Error("Enter a valid non-negative start time in seconds")
        val endSec = request.optionString("endSec", "15").trim().toDoubleOrNull()
            ?.takeIf { it.isFinite() && it >= 0.0 }
            ?: return ToolExecutionResult.Error("Enter a valid non-negative end time in seconds")
        if (endSec <= startSec) return ToolExecutionResult.Error("End time must be greater than start time")
        val startMsD = startSec * 1000.0
        val endMsD = endSec * 1000.0
        if (!startMsD.isFinite() || !endMsD.isFinite() || endMsD > Long.MAX_VALUE.toDouble()) {
            return ToolExecutionResult.Error("Time range is out of supported bounds")
        }
        val startMs = startMsD.toLong()
        val endMs = endMsD.toLong()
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
        } catch (ce: CancellationException) {
            outFile.delete()
            throw ce
        } catch (e: Exception) {
            outFile.delete()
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
        var out: File? = null
        return try {
            if (format.startsWith("WAV")) {
                onProgress(0.3f, "Decoding PCM samples…")
                val ctx = coroutineContext
                val pcm = AudioPcmEngine.decodeToPcm(context, uri) { ctx.ensureActive() }
                out = saf.createOutputFile("converted.wav")
                AudioPcmEngine.writeWav(pcm.samples, pcm.sampleRate, pcm.channels, out)
                ToolExecutionResult.FileOutput(
                    files = listOf(GeneratedFile(out.absolutePath, out.name, "audio/wav", out.length())),
                    stats = listOf(StatItem("Sample Rate", "${pcm.sampleRate} Hz"), StatItem("Channels", pcm.channels.toString())),
                    message = "Converted to WAV"
                )
            } else {
                onProgress(0.3f, "Transcoding to M4A…")
                out = saf.createOutputFile("converted.m4a")
                val edited = EditedMediaItem.Builder(MediaItem.fromUri(Uri.parse(uri))).build()
                runMedia3AudioExport(context, edited, out)
                ToolExecutionResult.FileOutput(
                    files = listOf(GeneratedFile(out.absolutePath, out.name, "audio/mp4", out.length())),
                    message = "Converted to M4A"
                )
            }
        } catch (ce: CancellationException) {
            out?.delete()
            throw ce
        } catch (e: Exception) {
            out?.delete()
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
            val rawDuration = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val rawBitrate = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
            val rawSampleRate = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
            val rawMime = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
            if (rawDuration == null && rawBitrate == null && rawSampleRate == null && rawMime == null) {
                return ToolExecutionResult.Error("Cannot read audio metadata from file")
            }
            val durationMs = rawDuration?.toLongOrNull() ?: 0L
            val bitrate = rawBitrate?.toLongOrNull()
            val sampleRate = rawSampleRate
            val title = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: "-"
            val artist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: "-"
            val album = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM) ?: "-"
            val mime = rawMime ?: "-"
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
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            ToolExecutionResult.Error("Cannot read audio metadata: ${e.message}")
        } finally {
            runCatching { mmr.release() }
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
        val rawSpeed = request.optionFloat("speed", 1.2f)
        if (!rawSpeed.isFinite() || rawSpeed <= 0f) {
            return ToolExecutionResult.Error("Speed multiplier must be a positive finite number")
        }
        val speed = rawSpeed.coerceIn(0.5f, 2.0f)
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
        } catch (ce: CancellationException) {
            out.delete()
            throw ce
        } catch (e: Exception) {
            out.delete()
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
        val gainPct = request.optionFloat("gainPct", 150f)
        if (!gainPct.isFinite() || gainPct <= 0f) {
            return ToolExecutionResult.Error("Volume gain must be a positive finite percentage")
        }
        val gain = gainPct / 100f
        var out: File? = null
        return try {
            onProgress(0.3f, "Adjusting PCM gain…")
            val ctx = coroutineContext
            val pcm = AudioPcmEngine.decodeToPcm(context, uri) { ctx.ensureActive() }
            val scaled = ShortArray(pcm.samples.size) { i ->
                (pcm.samples[i] * gain).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            out = saf.createOutputFile("volume_adjusted.wav")
            AudioPcmEngine.writeWav(scaled, pcm.sampleRate, pcm.channels, out)
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(out.absolutePath, out.name, "audio/wav", out.length())),
                stats = listOf(StatItem("Gain", "${gainPct.roundToInt()}%")),
                message = "Volume adjusted (${gainPct.roundToInt()}%)"
            )
        } catch (ce: CancellationException) {
            out?.delete()
            throw ce
        } catch (e: Exception) {
            out?.delete()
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
        var out: File? = null
        var bmp: Bitmap? = null
        return try {
            onProgress(0.3f, "Sampling audio waveform…")
            val ctx = coroutineContext
            val pcm = AudioPcmEngine.decodeToPcm(context, uri) { ctx.ensureActive() }
            if (pcm.samples.isEmpty()) {
                return ToolExecutionResult.Error("Audio stream produced no PCM samples")
            }
            val w = 1200
            val h = 360
            bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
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
            val total = pcm.samples.size
            val bars = 240
            val step = max(1, total / bars)
            val barSpacing = w.toFloat() / bars
            val midY = h / 2f
            for (b in 0 until bars) {
                val start = b * step
                if (start >= total) break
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
            out = saf.createOutputFile("waveform.png")
            out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(out.absolutePath, out.name, "image/png", out.length())),
                stats = listOf(StatItem("Sample Rate", "${pcm.sampleRate} Hz")),
                message = "Waveform rendered"
            )
        } catch (ce: CancellationException) {
            out?.delete()
            throw ce
        } catch (e: Exception) {
            out?.delete()
            ToolExecutionResult.Error("Waveform failed: ${e.message}")
        } finally {
            bmp?.let { if (!it.isRecycled) it.recycle() }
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
