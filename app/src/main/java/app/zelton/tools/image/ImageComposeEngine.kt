package app.zelton.tools.image

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

data class ExtractedColor(val hex: String, val red: Int, val green: Int, val blue: Int, val share: Double)

object ImageComposeEngine {

    fun watermark(bitmap: Bitmap, text: String, opacity: Float, sizePercent: Int, color: Int = Color.WHITE): Bitmap {
        val out = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            alpha = (opacity.coerceIn(0f, 1f) * 255).toInt()
            textSize = out.width * (sizePercent.coerceIn(2, 50) / 100f)
            isFakeBoldText = true
            setShadowLayer(4f, 1f, 1f, Color.argb(120, 0, 0, 0))
        }
        canvas.save()
        canvas.rotate(-28f, out.width / 2f, out.height / 2f)
        val textWidth = paint.measureText(text)
        val stepX = textWidth + paint.textSize
        val stepY = paint.textSize * 4
        var y = -out.height.toFloat()
        while (y < out.height * 2f) {
            var x = -out.width.toFloat()
            while (x < out.width * 2f) {
                canvas.drawText(text, x, y, paint)
                x += stepX
            }
            y += stepY
        }
        canvas.restore()
        return out
    }

    fun meme(bitmap: Bitmap, topText: String, bottomText: String): Bitmap {
        val out = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        fun draw(text: String, atTop: Boolean) {
            if (text.isBlank()) return
            var size = out.width / 10f
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
                setShadowLayer(6f, 0f, 2f, Color.BLACK)
            }
            paint.textSize = size
            val maxWidth = out.width * 0.94f
            while (paint.measureText(text) > maxWidth && size > 14f) {
                size -= 2f
                paint.textSize = size
            }
            val lines = wrapText(text, paint, maxWidth)
            val lineHeight = size * 1.15f
            var y = if (atTop) size * 1.2f else out.height - (lines.size - 1) * lineHeight - size * 0.6f
            lines.forEach { line ->
                canvas.drawText(line, out.width / 2f, y, paint)
                y += lineHeight
            }
        }
        draw(topText, true)
        draw(bottomText, false)
        return out
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(' ')
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "${current} $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return if (lines.isEmpty()) listOf(text) else lines
    }

    fun stitch(images: List<Bitmap>, vertical: Boolean): Bitmap {
        require(images.isNotEmpty()) { "Need at least one image" }
        return if (vertical) {
            val width = images.minOf { it.width }
            val scaled = images.map { if (it.width == width) it else ImageEngine.resize(it, width, (it.height.toDouble() * width / it.width).toInt()) }
            val height = scaled.sumOf { it.height }.coerceAtMost(20000)
            val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            var y = 0
            scaled.forEach {
                if (y < out.height) canvas.drawBitmap(it, 0f, y.toFloat(), null)
                y += it.height
            }
            out
        } else {
            val height = images.minOf { it.height }
            val scaled = images.map { if (it.height == height) it else ImageEngine.resize(it, (it.width.toDouble() * height / it.height).toInt(), height) }
            val width = scaled.sumOf { it.width }.coerceAtMost(20000)
            val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            var x = 0
            scaled.forEach {
                if (x < out.width) canvas.drawBitmap(it, x.toFloat(), 0f, null)
                x += it.width
            }
            out
        }
    }

    fun contactSheet(images: List<Bitmap>, columns: Int, cellSize: Int, background: Int = Color.parseColor("#12141C")): Bitmap {
        require(images.isNotEmpty()) { "Need at least one image" }
        val cols = columns.coerceIn(1, 8)
        val rows = (images.size + cols - 1) / cols
        val gap = (cellSize / 20).coerceAtLeast(4)
        val width = (cols * cellSize + (cols + 1) * gap).coerceAtMost(8192)
        val height = (rows * cellSize + (rows + 1) * gap).coerceAtMost(8192)
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(background)
        images.forEachIndexed { index, image ->
            val col = index % cols
            val row = index / cols
            val left = gap + col * (cellSize + gap)
            val top = gap + row * (cellSize + gap)
            val scale = min(cellSize.toFloat() / image.width, cellSize.toFloat() / image.height)
            val w = (image.width * scale).toInt()
            val h = (image.height * scale).toInt()
            val dx = left + (cellSize - w) / 2
            val dy = top + (cellSize - h) / 2
            canvas.drawBitmap(
                image,
                Rect(0, 0, image.width, image.height),
                Rect(dx, dy, dx + w, dy + h),
                Paint(Paint.FILTER_BITMAP_FLAG)
            )
        }
        return out
    }

    fun dominantColors(bitmap: Bitmap, count: Int = 8): List<ExtractedColor> {
        val small = Bitmap.createScaledBitmap(bitmap, 64, 64, true)
        val pixels = IntArray(small.width * small.height)
        small.getPixels(pixels, 0, small.width, 0, 0, small.width, small.height)
        val buckets = mutableMapOf<Int, Int>()
        for (p in pixels) {
            if ((p ushr 24) < 128) continue
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            val key = ((r / 24) shl 16) or ((g / 24) shl 8) or (b / 24)
            buckets[key] = (buckets[key] ?: 0) + 1
        }
        val total = buckets.values.sum().coerceAtLeast(1)
        return buckets.entries.sortedByDescending { it.value }.take(count).map { (key, value) ->
            val r = (((key shr 16) and 0xFF) * 24 + 12).coerceAtMost(255)
            val g = (((key shr 8) and 0xFF) * 24 + 12).coerceAtMost(255)
            val b = ((key and 0xFF) * 24 + 12).coerceAtMost(255)
            ExtractedColor("#%02X%02X%02X".format(r, g, b), r, g, b, value.toDouble() / total)
        }
    }

    fun removeSolidBackground(bitmap: Bitmap, tolerance: Int = 32): Bitmap {
        val out = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val w = out.width
        val h = out.height
        val pixels = IntArray(w * h)
        out.getPixels(pixels, 0, w, 0, 0, w, h)
        val corners = listOf(pixels[0], pixels[w - 1], pixels[(h - 1) * w], pixels[h * w - 1])
        val tol = tolerance.coerceIn(0, 255)
        fun close(c: Int, reference: Int): Boolean {
            val dr = abs(((c shr 16) and 0xFF) - ((reference shr 16) and 0xFF))
            val dg = abs(((c shr 8) and 0xFF) - ((reference shr 8) and 0xFF))
            val db = abs((c and 0xFF) - (reference and 0xFF))
            return dr + dg + db <= tol * 3
        }
        val visited = BooleanArray(w * h)
        val queue = ArrayDeque<Int>()
        val seeds = intArrayOf(0, w - 1, (h - 1) * w, h * w - 1)
        for (seed in seeds) {
            if (!visited[seed] && corners.any { close(pixels[seed], it) }) {
                queue.addLast(seed)
                visited[seed] = true
            }
        }
        while (queue.isNotEmpty()) {
            val index = queue.removeFirst()
            pixels[index] = pixels[index] and 0x00FFFFFF
            val x = index % w
            val y = index / w
            val neighbors = intArrayOf(
                if (x > 0) index - 1 else -1,
                if (x < w - 1) index + 1 else -1,
                if (y > 0) index - w else -1,
                if (y < h - 1) index + w else -1
            )
            for (n in neighbors) {
                if (n >= 0 && !visited[n] && corners.any { close(pixels[n], it) }) {
                    visited[n] = true
                    queue.addLast(n)
                }
            }
        }
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    fun exifMetadata(resolver: ContentResolver, uri: Uri): List<Pair<String, String>> {
        val rows = mutableListOf<Pair<String, String>>()
        val info = ImageEngine.inspect(resolver, uri)
        if (info != null) {
            rows.add("Dimensions" to "${info.width} x ${info.height}")
            rows.add("Aspect ratio" to "%.3f".format(info.width.toDouble() / info.height))
            rows.add("Megapixels" to "%.1f".format(info.width.toDouble() * info.height / 1_000_000.0))
            rows.add("MIME type" to info.mime)
        }
        try {
            resolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                fun add(key: String, label: String = key) {
                    exif.getAttribute(key)?.let { rows.add(label to it) }
                }
                add(ExifInterface.TAG_MAKE, "Camera make")
                add(ExifInterface.TAG_MODEL, "Camera model")
                add(ExifInterface.TAG_LENS_MODEL, "Lens")
                add(ExifInterface.TAG_F_NUMBER, "Aperture")
                add(ExifInterface.TAG_EXPOSURE_TIME, "Exposure")
                add(ExifInterface.TAG_ISO_SPEED, "ISO")
                add(ExifInterface.TAG_FOCAL_LENGTH, "Focal length")
                add(ExifInterface.TAG_DATETIME_ORIGINAL, "Date taken")
                add(ExifInterface.TAG_SOFTWARE, "Software")
                add(ExifInterface.TAG_ORIENTATION, "Orientation")
                add(ExifInterface.TAG_ARTIST, "Artist")
                add(ExifInterface.TAG_COPYRIGHT, "Copyright")
                val latLong = exif.latLong
                if (latLong != null) rows.add("GPS" to "%.6f, %.6f".format(latLong[0], latLong[1]))
            }
        } catch (_: Exception) {
        }
        return rows
    }

    fun rotateAny(bitmap: Bitmap, degrees: Float): Bitmap {
        val radians = Math.toRadians(degrees.toDouble())
        val cosV = abs(cos(radians))
        val sinV = abs(sin(radians))
        val newW = (bitmap.width * cosV + bitmap.height * sinV).toInt().coerceAtLeast(1)
        val newH = (bitmap.width * sinV + bitmap.height * cosV).toInt().coerceAtLeast(1)
        val out = Bitmap.createBitmap(newW, newH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val matrix = Matrix()
        matrix.postTranslate(-bitmap.width / 2f, -bitmap.height / 2f)
        matrix.postRotate(degrees)
        matrix.postTranslate(newW / 2f, newH / 2f)
        canvas.drawBitmap(bitmap, matrix, Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }
}
