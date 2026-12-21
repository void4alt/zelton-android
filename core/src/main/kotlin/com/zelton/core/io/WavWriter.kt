package com.zelton.core.io

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

object WavWriter {
    private const val CHUNK_SHORTS = 4096

    fun writeWav(samples: ShortArray, sampleRate: Int, channels: Int, outFile: File) {
        require(sampleRate > 0) { "Sample rate must be positive: $sampleRate" }
        require(channels in 1..8) { "Channel count must be between 1 and 8: $channels" }
        require(samples.isNotEmpty()) { "PCM samples cannot be empty" }
        val dataBytesLong = samples.size.toLong() * 2L
        require(dataBytesLong <= Int.MAX_VALUE - 36L) { "WAV payload exceeds RIFF size limit" }
        val dataBytes = dataBytesLong.toInt()
        val byteRateLong = sampleRate.toLong() * channels.toLong() * 2L
        require(byteRateLong <= Int.MAX_VALUE.toLong()) { "WAV byte rate overflows 32-bit header" }
        val byteRate = byteRateLong.toInt()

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
            val chunkBuffer = ByteBuffer.allocate(CHUNK_SHORTS * 2).order(ByteOrder.LITTLE_ENDIAN)
            var offset = 0
            while (offset < samples.size) {
                val count = minOf(CHUNK_SHORTS, samples.size - offset)
                chunkBuffer.clear()
                chunkBuffer.asShortBuffer().put(samples, offset, count)
                out.write(chunkBuffer.array(), 0, count * 2)
                offset += count
            }
        }
    }
}
