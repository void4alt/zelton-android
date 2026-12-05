package com.zelton.tools.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AudioToolsTest {
    @Test
    fun wavWriterProducesValidRiffHeaderAndPcmPayload() {
        val samples = shortArrayOf(0, 1000, -1000, 32767, -32768)
        val out = File.createTempFile("zelton_audio_", ".wav")
        try {
            AudioPcmEngine.writeWav(samples, sampleRate = 44100, channels = 1, outFile = out)
            val bytes = out.readBytes()
            assertEquals(44 + samples.size * 2, bytes.size)
            assertEquals("RIFF", String(bytes, 0, 4, Charsets.US_ASCII))
            assertEquals("WAVE", String(bytes, 8, 4, Charsets.US_ASCII))
            assertEquals("fmt ", String(bytes, 12, 4, Charsets.US_ASCII))
            assertEquals("data", String(bytes, 36, 4, Charsets.US_ASCII))
            assertTrue(AudioDescriptors.all.size == 6)
        } finally {
            out.delete()
        }
    }
}
