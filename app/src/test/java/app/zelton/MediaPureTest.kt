package app.zelton

import app.zelton.tools.media.GifEncoder
import app.zelton.tools.media.GifFrame
import app.zelton.tools.media.PcmData
import app.zelton.tools.media.WavEngine
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MediaPureTest {

    private fun pcm(samples: ShortArray, rate: Int = 8000, channels: Int = 1) = PcmData(rate, channels, samples)

    @Test
    fun wavHeaderIsValid() {
        val bytes = WavEngine.encode(pcm(ShortArray(16) { it.toShort() }))
        val header = String(bytes, 0, 4)
        assertThat(header).isEqualTo("RIFF")
        assertThat(String(bytes, 8, 4)).isEqualTo("WAVE")
        assertThat(bytes.size).isEqualTo(44 + 32)
    }

    @Test
    fun trimsPcmByTime() {
        val input = pcm(ShortArray(8000) { 1 }) // 1 second
        val trimmed = WavEngine.trim(input, 250, 750)
        assertThat(trimmed.samples.size).isEqualTo(4000)
    }

    @Test
    fun changesSpeedLength() {
        val input = pcm(ShortArray(8000) { 0 })
        val faster = WavEngine.changeSpeed(input, 2.0)
        assertThat(faster.samples.size).isEqualTo(4000)
        val slower = WavEngine.changeSpeed(input, 0.5)
        assertThat(slower.samples.size).isEqualTo(16000)
    }

    @Test
    fun changesVolumeWithClipping() {
        val input = pcm(shortArrayOf(1000, -1000, 30000, -30000))
        val louder = WavEngine.changeVolume(input, 2.0)
        assertThat(louder.samples[0].toInt()).isEqualTo(2000)
        assertThat(louder.samples[2].toInt()).isEqualTo(32767)
        assertThat(louder.samples[3].toInt()).isEqualTo(-32768)
    }

    @Test
    fun gifEncoderProducesGif89a() {
        val frame = GifFrame(IntArray(4 * 4) { 0xFF00FF00.toInt() }, 4, 4, 10)
        val bytes = GifEncoder.encode(listOf(frame, frame))
        assertThat(String(bytes, 0, 6)).isEqualTo("GIF89a")
        assertThat(bytes.last().toInt() and 0xFF).isEqualTo(0x3B)
        val png = String(bytes, 0, 6)
        assertThat(png).isNotEmpty()
    }

    @Test
    fun gifQuantizeMapsToPaletteRange() {
        assertThat(GifEncoder.quantize(0xFF000000.toInt())).isEqualTo(0)
        assertThat(GifEncoder.quantize(0xFFFFFFFF.toInt())).isAtMost(255)
    }
}
