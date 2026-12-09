package app.zelton.tools.media

data class PcmData(val sampleRate: Int, val channels: Int, val samples: ShortArray) {
    val durationMs: Long get() = if (sampleRate <= 0 || channels <= 0) 0 else samples.size.toLong() * 1000 / (sampleRate.toLong() * channels)
    fun frameCount(): Int = samples.size / channels
}

object WavEngine {

    fun encode(pcm: PcmData): ByteArray {
        val dataSize = pcm.samples.size * 2
        val out = java.io.ByteArrayOutputStream(44 + dataSize)
        fun writeInt(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
            out.write((v shr 16) and 0xFF)
            out.write((v shr 24) and 0xFF)
        }
        fun writeShort(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
        }
        out.write("RIFF".toByteArray())
        writeInt(36 + dataSize)
        out.write("WAVE".toByteArray())
        out.write("fmt ".toByteArray())
        writeInt(16)
        writeShort(1)
        writeShort(pcm.channels)
        writeInt(pcm.sampleRate)
        writeInt(pcm.sampleRate * pcm.channels * 2)
        writeShort(pcm.channels * 2)
        writeShort(16)
        out.write("data".toByteArray())
        writeInt(dataSize)
        val buffer = ByteArray(pcm.samples.size * 2)
        pcm.samples.forEachIndexed { index, sample ->
            buffer[index * 2] = (sample.toInt() and 0xFF).toByte()
            buffer[index * 2 + 1] = ((sample.toInt() shr 8) and 0xFF).toByte()
        }
        out.write(buffer)
        return out.toByteArray()
    }

    fun trim(pcm: PcmData, startMs: Long, endMs: Long): PcmData {
        val startFrame = (startMs.coerceAtLeast(0) * pcm.sampleRate / 1000).toInt()
        val endFrame = (endMs * pcm.sampleRate / 1000).toInt().coerceAtMost(pcm.frameCount())
        if (endFrame <= startFrame) return PcmData(pcm.sampleRate, pcm.channels, ShortArray(0))
        val slice = pcm.samples.copyOfRange(startFrame * pcm.channels, endFrame * pcm.channels)
        return PcmData(pcm.sampleRate, pcm.channels, slice)
    }

    fun changeSpeed(pcm: PcmData, speed: Double): PcmData {
        val rate = speed.coerceIn(0.25, 4.0)
        val frames = pcm.frameCount()
        val newFrames = (frames / rate).toInt().coerceAtLeast(1)
        val out = ShortArray(newFrames * pcm.channels)
        for (frame in 0 until newFrames) {
            val srcPos = frame * rate
            val srcIndex = srcPos.toInt().coerceIn(0, frames - 1)
            val nextIndex = (srcIndex + 1).coerceAtMost(frames - 1)
            val frac = srcPos - srcIndex
            for (ch in 0 until pcm.channels) {
                val a = pcm.samples[srcIndex * pcm.channels + ch].toDouble()
                val b = pcm.samples[nextIndex * pcm.channels + ch].toDouble()
                out[frame * pcm.channels + ch] = (a + (b - a) * frac).toInt().coerceIn(-32768, 32767).toShort()
            }
        }
        return PcmData(pcm.sampleRate, pcm.channels, out)
    }

    fun changeVolume(pcm: PcmData, gain: Double): PcmData {
        val g = gain.coerceIn(0.0, 8.0)
        val out = ShortArray(pcm.samples.size)
        pcm.samples.forEachIndexed { index, sample ->
            out[index] = (sample * g).toInt().coerceIn(-32768, 32767).toShort()
        }
        return PcmData(pcm.sampleRate, pcm.channels, out)
    }
}
