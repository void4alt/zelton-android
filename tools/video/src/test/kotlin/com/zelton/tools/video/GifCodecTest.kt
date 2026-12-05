package com.zelton.tools.video

import android.graphics.Bitmap
import android.graphics.Canvas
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
        val f1 = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply { Canvas(this).drawColor(Color.RED) }
        val f2 = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply { Canvas(this).drawColor(Color.BLUE) }
        val baos = ByteArrayOutputStream()
        GifCodec.encodeAnimatedGif(listOf(f1, f2), 10, baos)
        f1.recycle()
        f2.recycle()

        val bytes = baos.toByteArray()
        assertTrue(bytes.size > 50)
        val decoded = GifCodec.decodeGifFrames(bytes)
        assertEquals(2, decoded.size)
        assertEquals(16, decoded[0].width)
        decoded.forEach { it.recycle() }
    }
}
