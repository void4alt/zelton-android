package com.zelton.core.media

import android.graphics.Bitmap
import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GifCodecAndCaptionTest {

    @Test
    fun buildBoomerangFramesMirrorsInteriorFramesCleanly() {
        val f0 = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        val f1 = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        val f2 = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        try {
            assertEquals(listOf(f0, f1), GifCodec.buildBoomerangFrames(listOf(f0, f1)))
            assertEquals(listOf(f0, f1, f2, f1), GifCodec.buildBoomerangFrames(listOf(f0, f1, f2)))
        } finally {
            f0.recycle()
            f1.recycle()
            f2.recycle()
        }
    }

    @Test
    fun encodeAnimatedGifSupportsLoopCountDitherAndDisposalMethod2() {
        val f1 = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(255, 25, 25)) }
        val f2 = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(25, 25, 255)) }
        try {
            val infiniteBytes = ByteArrayOutputStream().use { out ->
                GifCodec.encodeAnimatedGif(listOf(f1, f2), delayCentiseconds = 10, out = out, dither = true, loopCount = 0)
                out.toByteArray()
            }
            val infiniteAscii = infiniteBytes.toString(Charsets.ISO_8859_1)
            assertTrue(infiniteAscii.startsWith("GIF89a"))
            assertTrue("Expected NETSCAPE2.0 block when loopCount == 0", infiniteAscii.contains("NETSCAPE2.0"))

            // GCE disposal method 2 => packed field 0x08 right after 0x21 0xF9 0x04
            var foundDisposal2 = false
            for (i in 0 until infiniteBytes.size - 3) {
                if (infiniteBytes[i] == 0x21.toByte() &&
                    infiniteBytes[i + 1] == 0xF9.toByte() &&
                    infiniteBytes[i + 2] == 0x04.toByte() &&
                    infiniteBytes[i + 3] == 0x08.toByte()
                ) {
                    foundDisposal2 = true
                    break
                }
            }
            assertTrue("Expected GCE disposal method 2 (0x08)", foundDisposal2)

            val playOnceBytes = ByteArrayOutputStream().use { out ->
                GifCodec.encodeAnimatedGif(listOf(f1, f2), delayCentiseconds = 10, out = out, dither = false, loopCount = 1)
                out.toByteArray()
            }
            assertFalse(
                "Expected NETSCAPE2.0 block omitted for play-once loopCount == 1",
                playOnceBytes.toString(Charsets.ISO_8859_1).contains("NETSCAPE2.0")
            )

            val decoded = GifCodec.decodeGifFrames(infiniteBytes)
            assertEquals(2, decoded.size)
            assertEquals(24, decoded[0].width)
            assertEquals(24, decoded[0].height)
            assertTrue(Color.red(decoded[0].getPixel(12, 12)) > 180)
            assertTrue(Color.blue(decoded[1].getPixel(12, 12)) > 180)
            decoded.forEach { it.recycle() }
        } finally {
            f1.recycle()
            f2.recycle()
        }
    }

    @Test
    fun captionBoxRendererExpandsCanvasWithoutCroppingOriginal() {
        val src = Bitmap.createBitmap(200, 120, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.RED)
        }
        val topWhite = CaptionBoxRenderer.applyCaptionBar(
            bitmap = src,
            text = "Top white caption wrapping across multiple lines cleanly",
            position = "Top",
            theme = "White",
            fontSize = "Medium",
            align = "Center"
        )
        val bottomDark = CaptionBoxRenderer.applyCaptionBar(
            bitmap = src,
            text = "Bottom dark caption",
            position = "Bottom",
            theme = "Dark",
            fontSize = "Large",
            align = "Left"
        )
        try {
            assertEquals(200, topWhite.width)
            assertTrue("Expected height > 120, got ${topWhite.height}", topWhite.height > 120)
            // Top bar corners should be white; original bottom row remains red
            assertEquals(Color.WHITE, topWhite.getPixel(2, 2))
            assertEquals(Color.RED, topWhite.getPixel(100, topWhite.height - 1))

            assertEquals(200, bottomDark.width)
            assertTrue(bottomDark.height > 120)
            // Original top row remains red; bottom caption bar corner is dark (#111827)
            assertEquals(Color.RED, bottomDark.getPixel(100, 0))
            assertEquals(Color.parseColor("#111827"), bottomDark.getPixel(2, bottomDark.height - 2))
        } finally {
            src.recycle()
            topWhite.recycle()
            bottomDark.recycle()
        }
    }
}
