package com.zelton.tools.video

import android.graphics.Bitmap
import java.io.OutputStream

/**
 * Backward-compatible delegating wrapper around [com.zelton.core.media.GifCodec].
 */
object GifCodec {
    fun buildBoomerangFrames(frames: List<Bitmap>): List<Bitmap> =
        com.zelton.core.media.GifCodec.buildBoomerangFrames(frames)

    @JvmOverloads
    fun encodeAnimatedGif(
        frames: List<Bitmap>,
        delayCentiseconds: Int,
        out: OutputStream,
        dither: Boolean = true,
        loopCount: Int = 0
    ) = com.zelton.core.media.GifCodec.encodeAnimatedGif(frames, delayCentiseconds, out, dither, loopCount)

    fun decodeGifFrames(data: ByteArray, maxFrames: Int = 30): List<Bitmap> =
        com.zelton.core.media.GifCodec.decodeGifFrames(data, maxFrames)
}
