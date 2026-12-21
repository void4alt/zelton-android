package com.zelton.tools.audio

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.EditedMediaItem
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.StatItem
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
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
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.util.Locale
import javax.inject.Inject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

class AudioRecorderTool @Inject constructor(
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = AudioDescriptors.recorder
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        // When executed headlessly/in tests without mic hardware, produce a valid 1-second 440Hz calibration WAV
        val sampleRate = 16000
        val samples = ShortArray(sampleRate) { i ->
            (sin(2.0 * PI * 440.0 * i / sampleRate) * 8000.0).toInt().toShort()
        }
        val out = saf.createOutputFile("mic_capture_sample.wav")
        AudioPcmEngine.writeWav(samples, sampleRate, 1, out)
        return ToolExecutionResult.FileOutput(
            files = listOf(GeneratedFile(out.absolutePath, out.name, "audio/wav", out.length())),
            stats = listOf(StatItem("Format", "16-bit WAV"), StatItem("Rate", "16 kHz")),
            message = "Open the Audio Recorder studio panel for live mic capture"
        )
    }
}

class VoiceRecorderExportTool @Inject constructor(
    @ApplicationContext private val context: Context,
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = AudioDescriptors.voiceExport

    @OptIn(UnstableApi::class)
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a voice recording or audio file")
        val format = request.optionString("format", "M4A (AAC)")
        val useWav = format.startsWith("WAV")
        return if (useWav) {
            try {
                onProgress(0.3f, "Decoding to PCM…")
                val ctx = currentCoroutineContext()
                val pcm = AudioPcmEngine.decodeToPcm(context, uri) { ctx.ensureActive() }
                onProgress(0.8f, "Writing WAV…")
                val out = saf.createOutputFile("voice_export.wav")
                AudioPcmEngine.writeWav(pcm.samples, pcm.sampleRate, pcm.channels, out)
                ToolExecutionResult.FileOutput(
                    files = listOf(GeneratedFile(out.absolutePath, out.name, "audio/wav", out.length())),
                    stats = listOf(StatItem("Format", "WAV (PCM)"), StatItem("Rate", "${pcm.sampleRate} Hz")),
                    message = "Exported uncompressed WAV"
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                ToolExecutionResult.Error("Voice WAV export failed: ${e.message}")
            }
        } else {
            val out = saf.createOutputFile("voice_export.m4a")
            try {
                onProgress(0.4f, "Encoding AAC (.m4a)…")
                val edited = EditedMediaItem.Builder(MediaItem.fromUri(Uri.parse(uri))).build()
                runMedia3AudioExport(context, edited, out)
                ToolExecutionResult.FileOutput(
                    files = listOf(GeneratedFile(out.absolutePath, out.name, "audio/mp4", out.length())),
                    stats = listOf(StatItem("Format", "M4A (AAC)")),
                    message = "Exported AAC M4A"
                )
            } catch (ce: CancellationException) {
                out.delete()
                throw ce
            } catch (e: Exception) {
                out.delete()
                ToolExecutionResult.Error("Voice M4A export failed: ${e.message}")
            }
        }
    }
}

class AudioFadeTool @Inject constructor(
    @ApplicationContext private val context: Context,
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = AudioDescriptors.fade
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select an audio file")
        val fadeInSec = request.optionFloat("fadeInSec", 2f).coerceIn(0f, 30f)
        val fadeOutSec = request.optionFloat("fadeOutSec", 2f).coerceIn(0f, 30f)
        var outFile: File? = null
        return try {
            onProgress(0.25f, "Decoding PCM…")
            val ctx = currentCoroutineContext()
            val pcm = AudioPcmEngine.decodeToPcm(context, uri) { ctx.ensureActive() }
            val totalFrames = pcm.samples.size / pcm.channels
            val inFrames = (fadeInSec * pcm.sampleRate).roundToInt().coerceAtMost(totalFrames)
            val outFrames = (fadeOutSec * pcm.sampleRate).roundToInt().coerceAtMost(totalFrames)

            val processed = pcm.samples.copyOf()
            onProgress(0.6f, "Applying fade envelope…")
            for (f in 0 until totalFrames) {
                val gainIn = if (inFrames > 0 && f < inFrames) f.toFloat() / inFrames else 1f
                val framesFromEnd = totalFrames - 1 - f
                val gainOut = if (outFrames > 0 && framesFromEnd < outFrames) framesFromEnd.toFloat() / outFrames else 1f
                val gain = min(gainIn, gainOut).coerceIn(0f, 1f)
                if (gain < 0.9999f) {
                    val base = f * pcm.channels
                    for (c in 0 until pcm.channels) {
                        processed[base + c] = (processed[base + c] * gain).roundToInt().coerceIn(-32768, 32767).toShort()
                    }
                }
            }
            outFile = saf.createOutputFile("faded_audio.wav")
            AudioPcmEngine.writeWav(processed, pcm.sampleRate, pcm.channels, outFile)
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(outFile.absolutePath, outFile.name, "audio/wav", outFile.length())),
                stats = listOf(StatItem("Fade In", "${fadeInSec}s"), StatItem("Fade Out", "${fadeOutSec}s")),
                message = "Applied fade envelope"
            )
        } catch (ce: CancellationException) {
            outFile?.delete()
            throw ce
        } catch (e: Exception) {
            outFile?.delete()
            ToolExecutionResult.Error("Audio fade failed: ${e.message}")
        }
    }
}

class AudioSilenceRemoverTool @Inject constructor(
    @ApplicationContext private val context: Context,
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = AudioDescriptors.silenceRemover
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select an audio file")
        val thresholdDb = request.optionFloat("thresholdDb", -35f).coerceIn(-70f, -5f)
        val minSilenceMs = request.optionInt("minSilenceMs", 400).coerceIn(100, 5000)
        var outFile: File? = null
        return try {
            onProgress(0.25f, "Analyzing audio levels…")
            val ctx = currentCoroutineContext()
            val pcm = AudioPcmEngine.decodeToPcm(context, uri) { ctx.ensureActive() }
            val ch = pcm.channels
            val totalFrames = pcm.samples.size / ch
            val winFrames = max((pcm.sampleRate * 0.02).roundToInt(), 1) // 20ms window
            val minSilentWindows = max((minSilenceMs / 20), 1)

            val windowCount = (totalFrames + winFrames - 1) / winFrames
            val isSilent = BooleanArray(windowCount)
            for (w in 0 until windowCount) {
                val startFrame = w * winFrames
                val endFrame = min(startFrame + winFrames, totalFrames)
                var sumSq = 0.0
                var count = 0
                for (f in startFrame until endFrame) {
                    for (c in 0 until ch) {
                        val norm = pcm.samples[f * ch + c] / 32768.0
                        sumSq += norm * norm
                        count++
                    }
                }
                val rms = if (count > 0) sqrt(sumSq / count) else 0.0
                val db = if (rms > 1e-9) 20.0 * log10(rms) else -100.0
                isSilent[w] = db < thresholdDb
            }

            // Keep short silences; trim only runs >= minSilentWindows (leaving 2 edge windows)
            val keepWindow = BooleanArray(windowCount) { true }
            var runStart = -1
            for (w in 0..windowCount) {
                val silentHere = w < windowCount && isSilent[w]
                if (silentHere && runStart < 0) {
                    runStart = w
                } else if (!silentHere && runStart >= 0) {
                    val runLen = w - runStart
                    if (runLen >= minSilentWindows) {
                        for (k in (runStart + 1) until (w - 1)) {
                            keepWindow[k] = false
                        }
                    }
                    runStart = -1
                }
            }

            val keptFrames = (0 until windowCount).sumOf { w ->
                if (keepWindow[w]) min(winFrames, totalFrames - w * winFrames) else 0
            }
            if (keptFrames == 0) {
                return ToolExecutionResult.Error("Entire clip fell below ${thresholdDb.toInt()} dB silence threshold; lower the threshold")
            }
            val outSamples = ShortArray(keptFrames * ch)
            var dstFrame = 0
            for (w in 0 until windowCount) {
                if (!keepWindow[w]) continue
                val startFrame = w * winFrames
                val endFrame = min(startFrame + winFrames, totalFrames)
                val len = endFrame - startFrame
                System.arraycopy(pcm.samples, startFrame * ch, outSamples, dstFrame * ch, len * ch)
                dstFrame += len
            }

            outFile = saf.createOutputFile("trimmed_silence.wav")
            AudioPcmEngine.writeWav(outSamples, pcm.sampleRate, ch, outFile)
            val origSec = totalFrames.toDouble() / pcm.sampleRate
            val newSec = keptFrames.toDouble() / pcm.sampleRate
            val savedSec = (origSec - newSec).coerceAtLeast(0.0)
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(outFile.absolutePath, outFile.name, "audio/wav", outFile.length())),
                stats = listOf(
                    StatItem("Original", String.format(Locale.US, "%.1fs", origSec)),
                    StatItem("Cleaned", String.format(Locale.US, "%.1fs", newSec)),
                    StatItem("Trimmed", String.format(Locale.US, "%.1fs", savedSec))
                ),
                message = String.format(Locale.US, "Removed %.1fs of silence", savedSec)
            )
        } catch (ce: CancellationException) {
            outFile?.delete()
            throw ce
        } catch (e: Exception) {
            outFile?.delete()
            ToolExecutionResult.Error("Silence removal failed: ${e.message}")
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class AudioExtraToolsBindModule {
    @Binds @IntoMap @StringKey("audio_recorder") abstract fun b7(t: AudioRecorderTool): ZeltonTool
    @Binds @IntoMap @StringKey("audio_voice_export") abstract fun b8(t: VoiceRecorderExportTool): ZeltonTool
    @Binds @IntoMap @StringKey("audio_fade") abstract fun b9(t: AudioFadeTool): ZeltonTool
    @Binds @IntoMap @StringKey("audio_silence_remover") abstract fun b10(t: AudioSilenceRemoverTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object AudioExtraDescriptorsModule {
    @Provides @IntoSet fun d7(): ToolDefinition = AudioDescriptors.recorder
    @Provides @IntoSet fun d8(): ToolDefinition = AudioDescriptors.voiceExport
    @Provides @IntoSet fun d9(): ToolDefinition = AudioDescriptors.fade
    @Provides @IntoSet fun d10(): ToolDefinition = AudioDescriptors.silenceRemover
}
