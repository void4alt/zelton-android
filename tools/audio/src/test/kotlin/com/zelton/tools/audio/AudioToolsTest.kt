package com.zelton.tools.audio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(RobolectricTestRunner::class)
class AudioToolsTest {

    @Test
    fun wavWriterProducesValidRiffHeaderAndPcmPayload() {
        val samples = shortArrayOf(0, 1000, -1000, 32767, -32768)
        val out = File.createTempFile("zelton_audio_", ".wav")
        try {
            AudioPcmEngine.writeWav(samples, sampleRate = 44100, channels = 2, outFile = out)
            val bytes = out.readBytes()
            val dataBytes = samples.size * 2
            assertEquals(44 + dataBytes, bytes.size)
            assertEquals("RIFF", String(bytes, 0, 4, Charsets.US_ASCII))
            assertEquals("WAVE", String(bytes, 8, 4, Charsets.US_ASCII))
            assertEquals("fmt ", String(bytes, 12, 4, Charsets.US_ASCII))
            assertEquals("data", String(bytes, 36, 4, Charsets.US_ASCII))

            val header = ByteBuffer.wrap(bytes, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
            assertEquals(36 + dataBytes, header.getInt(4))
            assertEquals(16, header.getInt(16))
            assertEquals(1.toShort(), header.getShort(20)) // PCM
            assertEquals(2.toShort(), header.getShort(22)) // channels
            assertEquals(44100, header.getInt(24)) // sample rate
            assertEquals(44100 * 2 * 2, header.getInt(28)) // byte rate
            assertEquals(4.toShort(), header.getShort(32)) // block align
            assertEquals(16.toShort(), header.getShort(34)) // bits per sample
            assertEquals(dataBytes, header.getInt(40))

            val decoded = ShortArray(samples.size)
            ByteBuffer.wrap(bytes, 44, dataBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(decoded)
            assertEquals(samples.toList(), decoded.toList())
            assertEquals(10, AudioDescriptors.all.size)
        } finally {
            out.delete()
        }
    }

    @Test
    fun wavWriterStreamsLargeChunkedPayloadsAccurately() {
        val samples = ShortArray(10_005) { idx -> ((idx * 37) % 32767 - 16384).toShort() }
        val out = File.createTempFile("zelton_audio_chunk_", ".wav")
        try {
            AudioPcmEngine.writeWav(samples, sampleRate = 48000, channels = 1, outFile = out)
            val bytes = out.readBytes()
            assertEquals(44 + samples.size * 2, bytes.size)
            val decoded = ShortArray(samples.size)
            ByteBuffer.wrap(bytes, 44, samples.size * 2).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(decoded)
            assertEquals(samples.toList(), decoded.toList())
        } finally {
            out.delete()
        }
    }

    @Test
    fun wavWriterRejectsInvalidParameters() {
        val out = File.createTempFile("zelton_audio_bad_", ".wav")
        try {
            val badCases = listOf(
                { AudioPcmEngine.writeWav(shortArrayOf(1), sampleRate = 0, channels = 1, outFile = out) },
                { AudioPcmEngine.writeWav(shortArrayOf(1), sampleRate = -44100, channels = 1, outFile = out) },
                { AudioPcmEngine.writeWav(shortArrayOf(1), sampleRate = 44100, channels = 0, outFile = out) },
                { AudioPcmEngine.writeWav(shortArrayOf(1), sampleRate = 44100, channels = 9, outFile = out) },
                { AudioPcmEngine.writeWav(shortArrayOf(), sampleRate = 44100, channels = 1, outFile = out) }
            )
            badCases.forEach { block ->
                var threw = false
                try {
                    block()
                } catch (_: IllegalArgumentException) {
                    threw = true
                }
                assertTrue("Expected IllegalArgumentException", threw)
            }
        } finally {
            out.delete()
        }
    }

    @Test
    fun audioTrimToolRejectsInvalidBoundsAndMissingUri() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val tool = AudioTrimTool(ctx, saf)

        assertTrue(tool.execute(ToolExecutionRequest()) is ToolExecutionResult.Error)

        val dummyUri = "file://${File(ctx.cacheDir, "dummy.mp3").absolutePath}"
        val invalidOptions = listOf(
            mapOf("startSec" to "-1", "endSec" to "5"),
            mapOf("startSec" to "0", "endSec" to "-5"),
            mapOf("startSec" to "NaN", "endSec" to "5"),
            mapOf("startSec" to "0", "endSec" to "Infinity"),
            mapOf("startSec" to "abc", "endSec" to "5"),
            mapOf("startSec" to "0", "endSec" to "xyz"),
            mapOf("startSec" to "10", "endSec" to "5"),
            mapOf("startSec" to "5", "endSec" to "5")
        )
        invalidOptions.forEach { opts ->
            val res = tool.execute(ToolExecutionRequest(inputUris = listOf(dummyUri), options = opts))
            assertTrue("Expected Error for options=$opts", res is ToolExecutionResult.Error)
        }
    }

    @Test
    fun audioToolsHandleMissingAndInvalidInputsCleanly() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        saf.clearAllCachedFiles()

        val badFile = File.createTempFile("not_audio_", ".mp3", ctx.cacheDir).apply { writeText("not audio data") }
        val badUri = "file://${badFile.absolutePath}"
        try {
            val convert = AudioConvertTool(ctx, saf)
            assertTrue(convert.execute(ToolExecutionRequest()) is ToolExecutionResult.Error)
            assertTrue(convert.execute(ToolExecutionRequest(inputUris = listOf(badUri), options = mapOf("format" to "WAV (PCM)"))) is ToolExecutionResult.Error)

            val metadata = AudioMetadataTool(ctx)
            assertTrue(metadata.execute(ToolExecutionRequest()) is ToolExecutionResult.Error)
            assertTrue(metadata.execute(ToolExecutionRequest(inputUris = listOf(badUri))) is ToolExecutionResult.Error)

            val speed = AudioSpeedTool(ctx, saf)
            assertTrue(speed.execute(ToolExecutionRequest()) is ToolExecutionResult.Error)
            assertTrue(speed.execute(ToolExecutionRequest(inputUris = listOf(badUri), options = mapOf("speed" to "NaN"))) is ToolExecutionResult.Error)
            assertTrue(speed.execute(ToolExecutionRequest(inputUris = listOf(badUri), options = mapOf("speed" to "0"))) is ToolExecutionResult.Error)

            val volume = AudioVolumeTool(ctx, saf)
            assertTrue(volume.execute(ToolExecutionRequest()) is ToolExecutionResult.Error)
            assertTrue(volume.execute(ToolExecutionRequest(inputUris = listOf(badUri), options = mapOf("gainPct" to "0"))) is ToolExecutionResult.Error)
            assertTrue(volume.execute(ToolExecutionRequest(inputUris = listOf(badUri), options = mapOf("gainPct" to "-10"))) is ToolExecutionResult.Error)
            assertTrue(volume.execute(ToolExecutionRequest(inputUris = listOf(badUri), options = mapOf("gainPct" to "NaN"))) is ToolExecutionResult.Error)
            assertTrue(volume.execute(ToolExecutionRequest(inputUris = listOf(badUri), options = mapOf("gainPct" to "150"))) is ToolExecutionResult.Error)

            val waveform = AudioWaveformTool(ctx, saf)
            assertTrue(waveform.execute(ToolExecutionRequest()) is ToolExecutionResult.Error)
            assertTrue(waveform.execute(ToolExecutionRequest(inputUris = listOf(badUri))) is ToolExecutionResult.Error)

            assertEquals(0, saf.outputExportDir().listFiles()?.size ?: 0)
        } finally {
            badFile.delete()
            saf.clearAllCachedFiles()
        }
    }
}
