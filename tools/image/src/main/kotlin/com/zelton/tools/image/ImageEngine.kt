package com.zelton.tools.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.os.Build
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.GeneratedFile
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object ImageEngine {

    fun decodeSafely(saf: SafFileHelper, uriString: String, maxDimension: Int = 4096): Pair<Bitmap, Long> {
        val bytes = saf.readBytes(uriString, maxBytes = 48L * 1024L * 1024L)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > maxDimension || bounds.outHeight / sample > maxDimension) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            ?: throw IllegalArgumentException("Unsupported or corrupted image file")
        return bmp to bytes.size.toLong()
    }

    fun compressFormat(formatName: String): Pair<Bitmap.CompressFormat, String> = when (formatName.uppercase(Locale.ROOT)) {
        "PNG" -> Bitmap.CompressFormat.PNG to "png"
        "WEBP" -> {
            val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            fmt to "webp"
        }
        else -> Bitmap.CompressFormat.JPEG to "jpg"
    }

    fun mimeForExt(ext: String): String = when (ext.lowercase(Locale.ROOT)) {
        "png" -> "image/png"
        "webp" -> "image/webp"
        "pdf" -> "application/pdf"
        else -> "image/jpeg"
    }

    fun saveBitmap(
        saf: SafFileHelper,
        bitmap: Bitmap,
        baseName: String,
        formatName: String,
        quality: Int
    ): GeneratedFile {
        val (fmt, ext) = compressFormat(formatName)
        val file = saf.createOutputFile("${baseName}.$ext")
        file.outputStream().use { out ->
            bitmap.compress(fmt, quality.coerceIn(1, 100), out)
        }
        return GeneratedFile(file.absolutePath, file.name, mimeForExt(ext), file.length())
    }

    fun applyColorMatrix(src: Bitmap, matrix: ColorMatrix): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    fun sepiaMatrix(): ColorMatrix = ColorMatrix(
        floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 0f,
            0.349f, 0.686f, 0.168f, 0f, 0f,
            0.272f, 0.534f, 0.131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )

    fun adjustBcs(brightness: Float, contrast: Float, saturation: Float): ColorMatrix {
        val cm = ColorMatrix()
        cm.setSaturation(saturation)
        val scale = contrast
        val translate = (-0.5f * scale + 0.5f) * 255f + brightness
        val bc = ColorMatrix(
            floatArrayOf(
                scale, 0f, 0f, 0f, translate,
                0f, scale, 0f, 0f, translate,
                0f, 0f, scale, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(bc)
        return cm
    }

    fun rotateBitmap(src: Bitmap, degrees: Float): Bitmap {
        val m = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
    }

    fun flipBitmap(src: Bitmap, horizontal: Boolean, vertical: Boolean): Bitmap {
        val m = Matrix().apply {
            postScale(if (horizontal) -1f else 1f, if (vertical) -1f else 1f)
        }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
    }

    fun pixelate(src: Bitmap, blockSize: Int): Bitmap {
        val b = blockSize.coerceIn(2, 100)
        val smallW = max(1, src.width / b)
        val smallH = max(1, src.height / b)
        val down = Bitmap.createScaledBitmap(src, smallW, smallH, false)
        val up = Bitmap.createScaledBitmap(down, src.width, src.height, false)
        if (down != src) down.recycle()
        return up
    }

    fun boxBlur(src: Bitmap, radius: Int): Bitmap {
        val r = radius.coerceIn(1, 25)
        val w = src.width
        val h = src.height
        val pix = IntArray(w * h)
        src.getPixels(pix, 0, w, 0, 0, w, h)
        val tmp = IntArray(w * h)
        val out = IntArray(w * h)
        val div = r * 2 + 1

        for (y in 0 until h) {
            var rSum = 0; var gSum = 0; var bSum = 0; var aSum = 0
            val rowOff = y * w
            for (k in -r..r) {
                val c = pix[rowOff + k.coerceIn(0, w - 1)]
                aSum += (c ushr 24) and 0xFF
                rSum += (c ushr 16) and 0xFF
                gSum += (c ushr 8) and 0xFF
                bSum += c and 0xFF
            }
            for (x in 0 until w) {
                tmp[rowOff + x] = ((aSum / div) shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                val outIdx = (x - r).coerceIn(0, w - 1)
                val inIdx = (x + r + 1).coerceIn(0, w - 1)
                val cOut = pix[rowOff + outIdx]
                val cIn = pix[rowOff + inIdx]
                aSum += ((cIn ushr 24) and 0xFF) - ((cOut ushr 24) and 0xFF)
                rSum += ((cIn ushr 16) and 0xFF) - ((cOut ushr 16) and 0xFF)
                gSum += ((cIn ushr 8) and 0xFF) - ((cOut ushr 8) and 0xFF)
                bSum += (cIn and 0xFF) - (cOut and 0xFF)
            }
        }
        for (x in 0 until w) {
            var rSum = 0; var gSum = 0; var bSum = 0; var aSum = 0
            for (k in -r..r) {
                val c = tmp[k.coerceIn(0, h - 1) * w + x]
                aSum += (c ushr 24) and 0xFF
                rSum += (c ushr 16) and 0xFF
                gSum += (c ushr 8) and 0xFF
                bSum += c and 0xFF
            }
            for (y in 0 until h) {
                out[y * w + x] = ((aSum / div) shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                val cOut = tmp[(y - r).coerceIn(0, h - 1) * w + x]
                val cIn = tmp[(y + r + 1).coerceIn(0, h - 1) * w + x]
                aSum += ((cIn ushr 24) and 0xFF) - ((cOut ushr 24) and 0xFF)
                rSum += ((cIn ushr 16) and 0xFF) - ((cOut ushr 16) and 0xFF)
                gSum += ((cIn ushr 8) and 0xFF) - ((cOut ushr 8) and 0xFF)
                bSum += (cIn and 0xFF) - (cOut and 0xFF)
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    fun sharpen(src: Bitmap, amount: Float = 1f): Bitmap {
        val w = src.width
        val h = src.height
        val pix = IntArray(w * h)
        src.getPixels(pix, 0, w, 0, 0, w, h)
        val out = IntArray(w * h)
        val center = 1f + 4f * amount
        val edge = -amount
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (x == 0 || y == 0 || x == w - 1 || y == h - 1) {
                    out[y * w + x] = pix[y * w + x]
                    continue
                }
                val c = pix[y * w + x]
                val n = pix[(y - 1) * w + x]
                val s = pix[(y + 1) * w + x]
                val e = pix[y * w + x + 1]
                val wP = pix[y * w + x - 1]
                val r = (Color.red(c) * center + (Color.red(n) + Color.red(s) + Color.red(e) + Color.red(wP)) * edge).roundToInt().coerceIn(0, 255)
                val g = (Color.green(c) * center + (Color.green(n) + Color.green(s) + Color.green(e) + Color.green(wP)) * edge).roundToInt().coerceIn(0, 255)
                val b = (Color.blue(c) * center + (Color.blue(n) + Color.blue(s) + Color.blue(e) + Color.blue(wP)) * edge).roundToInt().coerceIn(0, 255)
                out[y * w + x] = Color.argb(Color.alpha(c), r, g, b)
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    fun extractDominantColors(src: Bitmap, count: Int = 5): List<Pair<Int, Float>> {
        val scaled = Bitmap.createScaledBitmap(src, 48, 48, true)
        val pixels = IntArray(48 * 48)
        scaled.getPixels(pixels, 0, 48, 0, 0, 48, 48)
        if (scaled != src) scaled.recycle()
        val buckets = HashMap<Int, Int>()
        var total = 0
        for (p in pixels) {
            if (Color.alpha(p) < 128) continue
            val r = (Color.red(p) / 24) * 24 + 12
            val g = (Color.green(p) / 24) * 24 + 12
            val b = (Color.blue(p) / 24) * 24 + 12
            val key = Color.rgb(r.coerceAtMost(255), g.coerceAtMost(255), b.coerceAtMost(255))
            buckets[key] = (buckets[key] ?: 0) + 1
            total++
        }
        if (total == 0) return emptyList()
        return buckets.entries.sortedByDescending { it.value }.take(count).map {
            it.key to (it.value * 100f / total)
        }
    }

    fun removeSolidBackground(src: Bitmap, tolerance: Int, targetMode: String): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val refColor = when (targetMode) {
            "White" -> Color.WHITE
            "Green Screen" -> Color.GREEN
            else -> pixels[0] // Top-left corner auto-sample
        }
        val refR = Color.red(refColor)
        val refG = Color.green(refColor)
        val refB = Color.blue(refColor)
        val tolSq = tolerance * tolerance * 3
        for (i in pixels.indices) {
            val c = pixels[i]
            val dr = Color.red(c) - refR
            val dg = Color.green(c) - refG
            val db = Color.blue(c) - refB
            val distSq = dr * dr + dg * dg + db * db
            if (targetMode == "Green Screen") {
                val g = Color.green(c)
                if (g > Color.red(c) + 30 && g > Color.blue(c) + 30 && g > 80) {
                    pixels[i] = Color.TRANSPARENT
                }
            } else if (distSq <= tolSq) {
                pixels[i] = Color.TRANSPARENT
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    fun imagesToPdf(context: Context, bitmaps: List<Bitmap>, outFile: File) {
        PDFBoxResourceLoader.init(context.applicationContext)
        PDDocument().use { doc ->
            bitmaps.forEach { bmp ->
                val page = PDPage(PDRectangle(bmp.width.toFloat(), bmp.height.toFloat()))
                doc.addPage(page)
                val pdImage = JPEGFactory.createFromImage(doc, bmp, 0.90f)
                PDPageContentStream(doc, page).use { cs ->
                    cs.drawImage(pdImage, 0f, 0f, page.mediaBox.width, page.mediaBox.height)
                }
            }
            doc.save(outFile)
        }
    }
}
