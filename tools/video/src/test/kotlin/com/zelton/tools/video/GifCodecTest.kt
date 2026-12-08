package com.zelton.tools.video

import android.graphics.Bitmap
import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
class GifCodecTest {

    @Test
    fun encodeAndDecodeAnimatedGifRoundTrip() {
        val f1 = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
        val f2 = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
        val f3 = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.GREEN) }
        val baos = ByteArrayOutputStream()
        GifCodec.encodeAnimatedGif(listOf(f1, f2, f3), 10, baos)
        f1.recycle()
        f2.recycle()
        f3.recycle()

        val bytes = baos.toByteArray()
        assertTrue(bytes.size > 50)
        val decoded = GifCodec.decodeGifFrames(bytes)
        assertEquals(3, decoded.size)
        decoded.forEach {
            assertEquals(16, it.width)
            assertEquals(16, it.height)
        }
        assertEquals(Color.RED, decoded[0].getPixel(8, 8))
        assertEquals(Color.BLUE, decoded[1].getPixel(8, 8))
        assertEquals(Color.GREEN, decoded[2].getPixel(8, 8))
        decoded.forEach { it.recycle() }
    }

    @Test
    fun decodeRejectsInvalidHeaderAndTruncatedGif() {
        assertThrowsIAE { GifCodec.decodeGifFrames("NOT_A_GIF_FILE_12345".toByteArray()) }
        assertThrowsIAE { GifCodec.decodeGifFrames("GIF89a".toByteArray()) }

        // Truncated right after image descriptor
        val truncated = byteArrayOf(
            'G'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), '8'.code.toByte(), '9'.code.toByte(), 'a'.code.toByte(),
            4, 0, 4, 0, 0x00, 0, 0,
            0x2C, 0, 0, 0, 0, 4, 0, 4, 0
        )
        assertThrowsIAE { GifCodec.decodeGifFrames(truncated) }
    }

    @Test
    fun decodeRejectsGifBombOversizedCanvasAndFrameAndBadMinCodeSize() {
        // 65535 x 65535 canvas bomb
        val canvasBomb = byteArrayOf(
            'G'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), '8'.code.toByte(), '9'.code.toByte(), 'a'.code.toByte(),
            0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0x00, 0, 0, 0x3B
        )
        assertThrowsIAE { GifCodec.decodeGifFrames(canvasBomb) }

        // Valid 16x16 canvas with 65535x65535 frame descriptor bomb
        val frameBomb = byteArrayOf(
            'G'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), '8'.code.toByte(), '9'.code.toByte(), 'a'.code.toByte(),
            16, 0, 16, 0, 0x00, 0, 0,
            0x2C, 0, 0, 0, 0, 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0x00
        )
        assertThrowsIAE { GifCodec.decodeGifFrames(frameBomb) }

        // Invalid minCodeSize = 12 (table overflow) and 1
        for (badCodeSize in listOf(1, 12)) {
            val badLzw = byteArrayOf(
                'G'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), '8'.code.toByte(), '9'.code.toByte(), 'a'.code.toByte(),
                4, 0, 4, 0, 0x00, 0, 0,
                0x2C, 0, 0, 0, 0, 4, 0, 4, 0, 0x00,
                badCodeSize.toByte(), 0x00
            )
            assertThrowsIAE { GifCodec.decodeGifFrames(badLzw) }
        }
    }

    @Test
    fun decodeInterlacedGifMapsFourPassRowsCorrectly() {
        // 2x16 interlaced GIF with 4-color GCT:
        // pass 0 (rows 0, 8) -> color 0 (RED)
        // pass 1 (rows 4, 12) -> color 1 (GREEN)
        // pass 2 (rows 2, 6, 10, 14) -> color 2 (BLUE)
        // pass 3 (rows 1, 3, 5, 7, 9, 11, 13, 15) -> color 3 (WHITE)
        val w = 2
        val h = 16
        val baos = ByteArrayOutputStream()
        baos.write("GIF89a".toByteArray(Charsets.US_ASCII))
        baos.write(byteArrayOf(w.toByte(), 0, h.toByte(), 0, 0x81.toByte(), 0, 0)) // GCT 4 entries
        // 4 colors: RED, GREEN, BLUE, WHITE
        baos.write(byteArrayOf(255.toByte(), 0, 0))
        baos.write(byteArrayOf(0, 255.toByte(), 0))
        baos.write(byteArrayOf(0, 0, 255.toByte()))
        baos.write(byteArrayOf(255.toByte(), 255.toByte(), 255.toByte()))

        // Image descriptor with interlace flag 0x40
        baos.write(0x2C)
        baos.write(byteArrayOf(0, 0, 0, 0, w.toByte(), 0, h.toByte(), 0, 0x40))
        val minCodeSize = 2
        baos.write(minCodeSize)

        // Emit 3-bit LZW codes: clear(4), colorIdx, ... , eoi(5)
        val streamRowColors = IntArray(h)
        // First 2 rows in stream = pass 0 (y=0,8) -> color 0
        // Next 2 rows = pass 1 (y=4,12) -> color 1
        // Next 4 rows = pass 2 (y=2,6,10,14) -> color 2
        // Last 8 rows = pass 3 (odd y) -> color 3
        for (r in 0 until 2) streamRowColors[r] = 0
        for (r in 2 until 4) streamRowColors[r] = 1
        for (r in 4 until 8) streamRowColors[r] = 2
        for (r in 8 until 16) streamRowColors[r] = 3

        val lzwBytes = ByteArrayOutputStream()
        var acc = 0
        var bits = 0
        fun write3(code: Int) {
            acc = acc or (code shl bits)
            bits += 3
            while (bits >= 8) {
                lzwBytes.write(acc and 0xFF)
                acc = acc ushr 8
                bits -= 8
            }
        }
        for (row in 0 until h) {
            repeat(w) {
                write3(4) // clear
                write3(streamRowColors[row])
            }
        }
        write3(5) // eoi
        if (bits > 0) lzwBytes.write(acc and 0xFF)

        val payload = lzwBytes.toByteArray()
        var off = 0
        while (off < payload.size) {
            val chunk = minOf(255, payload.size - off)
            baos.write(chunk)
            baos.write(payload, off, chunk)
            off += chunk
        }
        baos.write(0)
        baos.write(0x3B)

        val frames = GifCodec.decodeGifFrames(baos.toByteArray())
        assertEquals(1, frames.size)
        val bmp = frames[0]
        try {
            assertEquals(Color.RED, bmp.getPixel(0, 0))
            assertEquals(Color.RED, bmp.getPixel(1, 8))
            assertEquals(Color.GREEN, bmp.getPixel(0, 4))
            assertEquals(Color.GREEN, bmp.getPixel(1, 12))
            assertEquals(Color.BLUE, bmp.getPixel(0, 2))
            assertEquals(Color.BLUE, bmp.getPixel(1, 14))
            assertEquals(Color.WHITE, bmp.getPixel(0, 1))
            assertEquals(Color.WHITE, bmp.getPixel(1, 15))
        } finally {
            bmp.recycle()
        }
    }

    @Test
    fun encodeRejectsEmptyFrames() {
        assertThrowsIAE { GifCodec.encodeAnimatedGif(emptyList(), 10, ByteArrayOutputStream()) }
    }

    @Test
    fun decodeRejectsMultiFrameGifExceedingTotalPixelBudget() {
        // 4000x4000 canvas (16M pixels <= 16.77M single-frame cap) with 3 minimal 1x1 frames (48M total > 32M budget)
        val w = 4000
        val h = 4000
        val baos = ByteArrayOutputStream()
        baos.write("GIF89a".toByteArray(Charsets.US_ASCII))
        baos.write(byteArrayOf((w and 0xFF).toByte(), (w ushr 8).toByte(), (h and 0xFF).toByte(), (h ushr 8).toByte()))
        baos.write(byteArrayOf(0x80.toByte(), 0, 0)) // GCT flag=1, 2 colors (6 bytes)
        baos.write(byteArrayOf(0, 0, 0, 255.toByte(), 255.toByte(), 255.toByte()))

        // Minimal LZW stream for 1x1 pixel (minCodeSize=2): clear(4)=100b, color(0)=000b, eoi(5)=101b -> 0x44, 0x01
        val minimalLzw = byteArrayOf(2, 2, 0x44, 0x01, 0)
        repeat(3) {
            baos.write(0x2C)
            baos.write(byteArrayOf(0, 0, 0, 0, 1, 0, 1, 0, 0x00))
            baos.write(minimalLzw)
        }
        baos.write(0x3B)

        assertThrowsIAE { GifCodec.decodeGifFrames(baos.toByteArray()) }
    }

    private fun assertThrowsIAE(block: () -> Unit) {
        var threw = false
        try {
            block()
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue("Expected IllegalArgumentException", threw)
    }
}
