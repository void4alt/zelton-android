package app.zelton.tools.image

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlin.math.max
import kotlin.math.min

data class ImageInfo(val width: Int, val height: Int, val mime: String)

enum class ImageFormat(val label: String, val extension: String, val mime: String) {
    JPEG("JPEG", "jpg", "image/jpeg"),
    PNG("PNG", "png", "image/png"),
    WEBP("WebP", "webp", "image/webp")
}

object ImageEngine {

    const val MAX_DIMENSION = 4096

    fun decode(resolver: ContentResolver, uri: Uri, maxDimension: Int = MAX_DIMENSION): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > maxDimension && sample < 16) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        return applyExifRotation(resolver, uri, bitmap)
    }

    fun inspect(resolver: ContentResolver, uri: Uri): ImageInfo? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val mime = resolver.getType(uri) ?: "image/*"
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        if (opts.outWidth <= 0) return null
        return ImageInfo(opts.outWidth, opts.outHeight, mime)
    }

    fun encode(bitmap: Bitmap, format: ImageFormat, quality: Int = 90): ByteArray {
        val stream = java.io.ByteArrayOutputStream()
        val compressFormat = when (format) {
            ImageFormat.JPEG -> Bitmap.CompressFormat.JPEG
            ImageFormat.PNG -> Bitmap.CompressFormat.PNG
            ImageFormat.WEBP -> Bitmap.CompressFormat.WEBP
        }
        val safe = if (format == ImageFormat.JPEG) flattenForJpeg(bitmap) else bitmap
        safe.compress(compressFormat, quality.coerceIn(1, 100), stream)
        if (safe !== bitmap) safe.recycle()
        return stream.toByteArray()
    }

    fun flattenForJpeg(bitmap: Bitmap, background: Int = Color.WHITE): Bitmap {
        if (bitmap.config != Bitmap.Config.ARGB_8888) return bitmap
        val out = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(background)
        canvas.drawBitmap(bitmap, 0f, 0f, null)
        return out
    }

    fun resize(bitmap: Bitmap, width: Int, height: Int): Bitmap {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        if (w == bitmap.width && h == bitmap.height) return bitmap
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    fun resizePercent(bitmap: Bitmap, percent: Int): Bitmap {
        val factor = percent.coerceIn(1, 400) / 100.0
        return resize(bitmap, (bitmap.width * factor).toInt(), (bitmap.height * factor).toInt())
    }

    fun crop(bitmap: Bitmap, left: Int, top: Int, right: Int, bottom: Int): Bitmap {
        val l = left.coerceIn(0, bitmap.width - 1)
        val t = top.coerceIn(0, bitmap.height - 1)
        val r = right.coerceIn(l + 1, bitmap.width)
        val b = bottom.coerceIn(t + 1, bitmap.height)
        return Bitmap.createBitmap(bitmap, l, t, r - l, b - t)
    }

    fun rotate(bitmap: Bitmap, degrees: Int): Bitmap {
        val norm = ((degrees % 360) + 360) % 360
        if (norm == 0) return bitmap
        val matrix = Matrix().apply { postRotate(norm.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    fun flip(bitmap: Bitmap, horizontal: Boolean): Bitmap {
        val matrix = Matrix().apply {
            if (horizontal) postScale(-1f, 1f) else postScale(1f, -1f)
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    fun grayscale(bitmap: Bitmap): Bitmap = applyColorMatrix(
        bitmap,
        ColorMatrix().apply { setSaturation(0f) }
    )

    fun sepia(bitmap: Bitmap): Bitmap = applyColorMatrix(
        bitmap,
        ColorMatrix(
            floatArrayOf(
                0.393f, 0.769f, 0.189f, 0f, 0f,
                0.349f, 0.686f, 0.168f, 0f, 0f,
                0.272f, 0.534f, 0.131f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )

    enum class FilterPreset(val label: String) {
        VINTAGE("Vintage"), WARM("Warm"), COOL("Cool"), PUNCH("Punch"),
        MONO("Mono"), INVERT("Invert"), HIGH_CONTRAST("High contrast"), FADE("Fade")
    }

    fun preset(bitmap: Bitmap, preset: FilterPreset): Bitmap = when (preset) {
        FilterPreset.VINTAGE -> applyColorMatrix(bitmap, ColorMatrix(floatArrayOf(
            0.62f, 0.32f, 0.12f, 0f, 18f,
            0.28f, 0.62f, 0.10f, 0f, 12f,
            0.18f, 0.24f, 0.42f, 0f, 8f,
            0f, 0f, 0f, 1f, 0f
        )))
        FilterPreset.WARM -> applyColorMatrix(bitmap, ColorMatrix(floatArrayOf(
            1.12f, 0f, 0f, 0f, 8f,
            0f, 1.04f, 0f, 0f, 4f,
            0f, 0f, 0.90f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f
        )))
        FilterPreset.COOL -> applyColorMatrix(bitmap, ColorMatrix(floatArrayOf(
            0.90f, 0f, 0f, 0f, -4f,
            0f, 1.00f, 0f, 0f, 2f,
            0f, 0f, 1.16f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f
        )))
        FilterPreset.PUNCH -> applyColorMatrix(bitmap, ColorMatrix().apply {
            setSaturation(1.35f)
            postConcat(ColorMatrix(floatArrayOf(
                1.08f, 0f, 0f, 0f, -4f,
                0f, 1.08f, 0f, 0f, -4f,
                0f, 0f, 1.08f, 0f, -4f,
                0f, 0f, 0f, 1f, 0f
            )))
        })
        FilterPreset.MONO -> grayscale(bitmap)
        FilterPreset.INVERT -> applyColorMatrix(bitmap, ColorMatrix(floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f
        )))
        FilterPreset.HIGH_CONTRAST -> applyColorMatrix(bitmap, ColorMatrix(floatArrayOf(
            1.6f, 0f, 0f, 0f, -60f,
            0f, 1.6f, 0f, 0f, -60f,
            0f, 0f, 1.6f, 0f, -60f,
            0f, 0f, 0f, 1f, 0f
        )))
        FilterPreset.FADE -> applyColorMatrix(bitmap, ColorMatrix(floatArrayOf(
            0.88f, 0f, 0f, 0f, 22f,
            0f, 0.88f, 0f, 0f, 22f,
            0f, 0f, 0.88f, 0f, 22f,
            0f, 0f, 0f, 1f, 0f
        )))
    }

    fun applyColorMatrix(bitmap: Bitmap, matrix: ColorMatrix): Bitmap {
        val out = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { colorFilter = ColorMatrixColorFilter(matrix) }
        Canvas(out).drawBitmap(bitmap, 0f, 0f, paint)
        return out
    }

    fun pixelate(bitmap: Bitmap, blockSize: Int): Bitmap {
        val block = blockSize.coerceIn(2, 128)
        val smallW = max(1, bitmap.width / block)
        val smallH = max(1, bitmap.height / block)
        val small = Bitmap.createScaledBitmap(bitmap, smallW, smallH, true)
        val out = Bitmap.createScaledBitmap(small, bitmap.width, bitmap.height, false)
        if (small !== out) small.recycle()
        return out
    }

    fun boxBlur(bitmap: Bitmap, radius: Int): Bitmap {
        if (radius <= 0) return bitmap
        val w = bitmap.width
        val h = bitmap.height
        var pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        repeat(3) {
            val temp = IntArray(pixels.size)
            blurPass(pixels, temp, w, h, radius, true)
            blurPass(temp, pixels, w, h, radius, false)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun blurPass(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int, horizontal: Boolean) {
        val outer = if (horizontal) h else w
        val inner = if (horizontal) w else h
        val r = min(radius, inner - 1)
        for (o in 0 until outer) {
            var sumR = 0L
            var sumG = 0L
            var sumB = 0L
            var sumA = 0L
            var count = 0
            for (i in -r..r) {
                val idx = if (horizontal) o * w + i.coerceIn(0, inner - 1) else i.coerceIn(0, inner - 1) * w + o
                val c = src[idx]
                sumR += (c shr 16) and 0xFF
                sumG += (c shr 8) and 0xFF
                sumB += c and 0xFF
                sumA += (c ushr 24)
                count++
            }
            for (i in 0 until inner) {
                val idx = if (horizontal) o * w + i else i * w + o
                dst[idx] = Color.argb((sumA / count).toInt(), (sumR / count).toInt(), (sumG / count).toInt(), (sumB / count).toInt())
                val removeIdx = if (horizontal) o * w + (i - r).coerceIn(0, inner - 1) else (i - r).coerceIn(0, inner - 1) * w + o
                val addIdx = if (horizontal) o * w + (i + r + 1).coerceIn(0, inner - 1) else (i + r + 1).coerceIn(0, inner - 1) * w + o
                val remove = src[removeIdx]
                val add = src[addIdx]
                sumR += ((add shr 16) and 0xFF) - ((remove shr 16) and 0xFF)
                sumG += ((add shr 8) and 0xFF) - ((remove shr 8) and 0xFF)
                sumB += (add and 0xFF) - (remove and 0xFF)
                sumA += (add ushr 24) - (remove ushr 24)
            }
        }
    }

    fun sharpen(bitmap: Bitmap, strength: Float): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val src = IntArray(w * h)
        bitmap.getPixels(src, 0, w, 0, 0, w, h)
        val out = IntArray(w * h)
        val center = 1f + 4f * strength
        val edge = -strength
        for (y in 0 until h) {
            for (x in 0 until w) {
                val i = y * w + x
                fun at(xx: Int, yy: Int): Int = src[yy.coerceIn(0, h - 1) * w + xx.coerceIn(0, w - 1)]
                val c = at(x, y)
                val up = at(x, y - 1)
                val down = at(x, y + 1)
                val left = at(x - 1, y)
                val right = at(x + 1, y)
                fun channel(shift: Int): Int {
                    val v = center * ((c shr shift) and 0xFF) +
                        edge * (((up shr shift) and 0xFF) + ((down shr shift) and 0xFF) + ((left shr shift) and 0xFF) + ((right shr shift) and 0xFF))
                    return v.toInt().coerceIn(0, 255)
                }
                out[i] = Color.argb((c ushr 24), channel(16), channel(8), channel(0))
            }
        }
        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        result.setPixels(out, 0, w, 0, 0, w, h)
        return result
    }

    private fun applyExifRotation(resolver: ContentResolver, uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = try {
            resolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
