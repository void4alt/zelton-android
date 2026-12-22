package com.zelton.tools.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.zelton.core.io.SafFileHelper
import com.zelton.core.media.CaptionBoxRenderer
import com.zelton.core.media.GifCodec
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.StatItem
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ZeltonTool
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet
import dagger.multibindings.StringKey
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class HandwritingPreviewTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.handwritingPreview
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter text to render")
        val style = request.optionString("style", "Cursive Script")
        val paper = request.optionString("paper", "Ruled Notebook")
        val ink = request.optionString("ink", "Blue Pen")

        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bgColor = when (paper) {
            "Cream Parchment" -> Color.rgb(250, 243, 224)
            "Plain White" -> Color.WHITE
            else -> Color.rgb(252, 252, 250)
        }
        canvas.drawColor(bgColor)

        val linePaint = Paint().apply { strokeWidth = 2f }
        if (paper == "Ruled Notebook") {
            linePaint.color = Color.rgb(186, 214, 247)
            var y = 120f
            while (y < h - 60f) {
                canvas.drawLine(64f, y, w - 64f, y, linePaint)
                y += 56f
            }
            linePaint.color = Color.rgb(239, 154, 154)
            canvas.drawLine(128f, 40f, 128f, h - 40f, linePaint)
        } else if (paper == "Grid Paper") {
            linePaint.color = Color.rgb(220, 228, 238)
            var x = 60f
            while (x < w - 40f) { canvas.drawLine(x, 40f, x, h - 40f, linePaint); x += 48f }
            var y = 60f
            while (y < h - 40f) { canvas.drawLine(40f, y, w - 40f, y, linePaint); y += 48f }
        }

        val inkColor = when (ink) {
            "Black Ink" -> Color.rgb(24, 24, 27)
            "Sepia Ink" -> Color.rgb(92, 58, 33)
            else -> Color.rgb(25, 58, 150)
        }
        val tf = when (style) {
            "Classic Serif" -> Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            "Clean Sans" -> Typeface.SANS_SERIF
            "Monospace Lab" -> Typeface.MONOSPACE
            else -> Typeface.create("cursive", Typeface.NORMAL)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 40f
            typeface = tf
        }

        val startX = if (paper == "Ruled Notebook") 152f else 84f
        val maxW = w - startX - 72f
        var y = 112f
        request.textInput.lines().forEach { line ->
            val words = line.split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) {
                y += 56f
            } else {
                val cur = StringBuilder()
                for (word in words) {
                    val cand = if (cur.isEmpty()) word else "$cur $word"
                    if (paint.measureText(cand) <= maxW) {
                        cur.clear(); cur.append(cand)
                    } else {
                        if (y < h - 60f) canvas.drawText(cur.toString(), startX, y, paint)
                        y += 56f
                        cur.clear(); cur.append(word)
                    }
                }
                if (cur.isNotEmpty() && y < h - 60f) {
                    canvas.drawText(cur.toString(), startX, y, paint)
                    y += 56f
                }
            }
        }
        val out = try {
            ImageEngine.saveBitmap(saf, bmp, "handwriting_preview", "PNG", 100)
        } finally {
            bmp.recycle()
        }
        return ToolExecutionResult.FileOutput(listOf(out), message = "Handwriting PNG ready")
    }
}

class SignatureCreatorTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.signatureCreator
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val text = request.optionString("typedName", "Signature").ifBlank { "Signature" }
        val ink = when (request.optionString("ink", "Black")) {
            "Navy Blue" -> Color.rgb(15, 45, 115)
            "Honey Amber" -> Color.rgb(180, 100, 10)
            else -> Color.BLACK
        }
        val w = 900
        val h = 320
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.TRANSPARENT)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 96f
            typeface = Typeface.create("cursive", Typeface.ITALIC)
            textSkewX = -0.18f
        }
        val tw = paint.measureText(text)
        canvas.drawText(text, ((w - tw) / 2f).coerceAtLeast(32f), 190f, paint)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            style = Paint.Style.STROKE
            strokeWidth = 5f
            strokeCap = Paint.Cap.ROUND
        }
        val flourish = Path().apply {
            moveTo(120f, 232f)
            quadTo(w / 2f, 208f, w - 120f, 224f)
        }
        canvas.drawPath(flourish, strokePaint)
        val out = try {
            ImageEngine.saveBitmap(saf, bmp, "signature", "PNG", 100)
        } finally {
            bmp.recycle()
        }
        return ToolExecutionResult.FileOutput(listOf(out), message = "Transparent signature PNG ready")
    }
}

internal fun cropCenterAspectAndResize(src: Bitmap, targetW: Int, targetH: Int, borderColor: Int? = null): Bitmap {
    val srcAspect = src.width.toDouble() / max(src.height, 1)
    val dstAspect = targetW.toDouble() / max(targetH, 1)
    val cropW: Int
    val cropH: Int
    if (srcAspect > dstAspect) {
        cropH = src.height
        cropW = (src.height * dstAspect).roundToInt().coerceIn(1, src.width)
    } else {
        cropW = src.width
        cropH = (src.width / dstAspect).roundToInt().coerceIn(1, src.height)
    }
    val x = ((src.width - cropW) / 2).coerceAtLeast(0)
    val y = ((src.height - cropH) / 2).coerceAtLeast(0)

    val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    if (borderColor != null) canvas.drawColor(borderColor)
    canvas.drawBitmap(src, Rect(x, y, x + cropW, y + cropH), Rect(0, 0, targetW, targetH), Paint(Paint.FILTER_BITMAP_FLAG))
    return out
}

class IdPhotoMakerTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.idPhoto
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a portrait photo")
        val (w, h) = when {
            request.optionString("preset", "").startsWith("25") -> 295 to 413
            request.optionString("preset", "").startsWith("1×1") -> 300 to 300
            else -> 413 to 531
        }
        val bg = when (request.optionString("bg", "White")) {
            "Light Blue" -> Color.rgb(219, 234, 254)
            "Light Gray" -> Color.rgb(241, 245, 249)
            else -> Color.WHITE
        }
        val (bmp, _) = ImageEngine.decodeSafely(saf, uri, 4096)
        var outBmp: Bitmap? = null
        return try {
            outBmp = cropCenterAspectAndResize(bmp, w, h, bg)
            val canvas = Canvas(outBmp)
            val border = Paint().apply {
                style = Paint.Style.STROKE
                color = bg
                strokeWidth = 6f
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), border)
            val out = ImageEngine.saveBitmap(saf, outBmp, "id_photo_${w}x${h}", "JPEG", 95)
            ToolExecutionResult.FileOutput(listOf(out), stats = listOf(StatItem("Pixels", "${w}×${h}"), StatItem("DPI", "300")), message = "ID photo ready (${w}×${h} px @ 300 DPI)")
        } finally {
            if (outBmp != null && !outBmp.isRecycled) outBmp.recycle()
            if (!bmp.isRecycled) bmp.recycle()
        }
    }
}

class PassportPhotoResizerTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.passportPhoto
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a portrait photo")
        val std = request.optionString("standard", "India")
        val (w, h) = when {
            std.startsWith("US") -> 600 to 600
            std.startsWith("China") -> 390 to 567
            else -> 413 to 531
        }
        val makeSheet = request.optionBoolean("printSheet", true)
        val (bmp, _) = ImageEngine.decodeSafely(saf, uri, 4096)
        var single: Bitmap? = null
        var sheet: Bitmap? = null
        return try {
            single = cropCenterAspectAndResize(bmp, w, h, Color.WHITE)
            val files = mutableListOf<GeneratedFile>()
            files.add(ImageEngine.saveBitmap(saf, single, "passport_single_${w}x${h}", "JPEG", 96))
            if (makeSheet) {
                // 4x6 inch @ 300 DPI = 1800 x 1200 px
                val sheetW = 1800
                val sheetH = 1200
                sheet = Bitmap.createBitmap(sheetW, sheetH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(sheet)
                canvas.drawColor(Color.WHITE)
                val cols = (sheetW - 60) / (w + 30)
                val rows = (sheetH - 60) / (h + 30)
                val startX = (sheetW - (cols * w + (cols - 1) * 30)) / 2
                val startY = (sheetH - (rows * h + (rows - 1) * 30)) / 2
                val border = Paint().apply { style = Paint.Style.STROKE; color = Color.LTGRAY; strokeWidth = 2f }
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val px = startX + c * (w + 30)
                        val py = startY + r * (h + 30)
                        canvas.drawBitmap(single, px.toFloat(), py.toFloat(), null)
                        canvas.drawRect(px.toFloat(), py.toFloat(), (px + w).toFloat(), (py + h).toFloat(), border)
                    }
                }
                files.add(ImageEngine.saveBitmap(saf, sheet, "passport_sheet_4x6", "JPEG", 95))
            }
            ToolExecutionResult.FileOutput(files, stats = listOf(StatItem("Single", "${w}×${h}"), StatItem("Files", files.size.toString())), message = "Passport photo ready")
        } finally {
            if (sheet != null && !sheet.isRecycled) sheet.recycle()
            if (single != null && !single.isRecycled) single.recycle()
            if (!bmp.isRecycled) bmp.recycle()
        }
    }
}

class ImageDpiCalculatorTool @Inject constructor() : ZeltonTool {
    override val definition = ImageDescriptors.dpiCalc
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val w = request.optionString("widthPx", "2400").trim().toDoubleOrNull()?.takeIf { it > 0 }
            ?: return ToolExecutionResult.Error("Enter positive pixel width")
        val h = request.optionString("heightPx", "3000").trim().toDoubleOrNull()?.takeIf { it > 0 }
            ?: return ToolExecutionResult.Error("Enter positive pixel height")
        val dpi = request.optionString("dpi", "300").trim().toDoubleOrNull()?.takeIf { it > 0 }
            ?: return ToolExecutionResult.Error("Enter positive DPI")
        val inW = w / dpi; val inH = h / dpi
        val cmW = inW * 2.54; val cmH = inH * 2.54
        val mmW = cmW * 10.0; val mmH = cmH * 10.0
        val mp = (w * h) / 1_000_000.0
        val out = buildString {
            appendLine("Pixel Dimensions: ${w.toInt()} × ${h.toInt()} px (${String.format(Locale.US, "%.2f", mp)} MP)")
            appendLine("Print Density: ${dpi.toInt()} DPI / PPI")
            appendLine()
            appendLine("Physical Print Size:")
            appendLine("• Inches: ${String.format(Locale.US, "%.2f × %.2f", inW, inH)} in")
            appendLine("• Centimeters: ${String.format(Locale.US, "%.2f × %.2f", cmW, cmH)} cm")
            appendLine("• Millimeters: ${String.format(Locale.US, "%.1f × %.1f", mmW, mmH)} mm")
            appendLine()
            appendLine("Quality Guidance:")
            appendLine("• At 300 DPI (magazine/photo): ${String.format(Locale.US, "%.1f × %.1f", w / 300.0, h / 300.0)} in max")
            appendLine("• At 150 DPI (poster/flyer): ${String.format(Locale.US, "%.1f × %.1f", w / 150.0, h / 150.0)} in max")
        }.trimEnd()
        return ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Print", String.format(Locale.US, "%.1f×%.1f in", inW, inH))))
    }
}

class ImageAspectRatioTool @Inject constructor() : ZeltonTool {
    override val definition = ImageDescriptors.aspectRatio
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val w = request.optionString("width", "1920").trim().toIntOrNull()?.takeIf { it > 0 }
            ?: return ToolExecutionResult.Error("Enter positive integer width")
        val h = request.optionString("height", "1080").trim().toIntOrNull()?.takeIf { it > 0 }
            ?: return ToolExecutionResult.Error("Enter positive integer height")
        fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
        val g = gcd(w, h)
        val rw = w / g; val rh = h / g
        val dec = w.toDouble() / h
        val newW = request.optionString("newWidth", "").trim().toIntOrNull()?.takeIf { it > 0 }
        val scaledLine = newW?.let { nw ->
            val nh = (nw.toDouble() / dec).roundToInt().coerceAtLeast(1)
            "Scaled to width $nw -> $nw × $nh px"
        } ?: ""
        val out = buildString {
            appendLine("Dimensions: $w × $h px")
            appendLine("Exact Aspect Ratio: $rw:$rh")
            appendLine("Decimal Ratio: ${String.format(Locale.US, "%.4f", dec)}:1")
            appendLine("Orientation: ${if (w > h) "Landscape" else if (h > w) "Portrait" else "Square"}")
            if (scaledLine.isNotEmpty()) appendLine(scaledLine)
        }.trimEnd()
        return ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Ratio", "$rw:$rh")))
    }
}

class FaviconGeneratorTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.faviconGen
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a square logo image")
        val (bmp, _) = ImageEngine.decodeSafely(saf, uri, 2048)
        val sizes = listOf(16, 32, 48, 180, 192)
        val files = mutableListOf<GeneratedFile>()
        try {
            var icoPng32: ByteArray? = null
            for (sz in sizes) {
                val scaled = cropCenterAspectAndResize(bmp, sz, sz)
                try {
                    if (sz == 32) {
                        val baos = ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.PNG, 100, baos)
                        icoPng32 = baos.toByteArray()
                    }
                    val label = if (sz == 180) "apple-touch-icon.png" else "favicon-${sz}x${sz}.png"
                    val f = saf.createOutputFile(label)
                    f.outputStream().use { scaled.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    files.add(GeneratedFile(f.absolutePath, label, "image/png", f.length()))
                } finally {
                    scaled.recycle()
                }
            }
            if (icoPng32 != null) {
                val icoFile = saf.createOutputFile("favicon.ico")
                writeSinglePngIco(icoPng32, 32, icoFile)
                files.add(GeneratedFile(icoFile.absolutePath, "favicon.ico", "image/x-icon", icoFile.length()))
            }
            return ToolExecutionResult.FileOutput(
                files = files,
                stats = listOf(StatItem("Icons", files.size.toString())),
                message = "Generated ${files.size} favicon files (PNG + ICO)"
            )
        } finally {
            if (!bmp.isRecycled) bmp.recycle()
        }
    }

    private fun writeSinglePngIco(pngBytes: ByteArray, size: Int, outFile: java.io.File) {
        val header = ByteBuffer.allocate(22).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(0) // reserved
            putShort(1) // type = ICO
            putShort(1) // image count = 1
            put(size.toByte())
            put(size.toByte())
            put(0) // palette
            put(0) // reserved
            putShort(1) // planes
            putShort(32) // bpp
            putInt(pngBytes.size)
            putInt(22) // offset
        }.array()
        outFile.outputStream().use { os ->
            os.write(header)
            os.write(pngBytes)
        }
    }
}

class AppIconGeneratorTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.appIconGen
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select an app icon image")
        val rounded = request.optionBoolean("rounded", false)
        val (bmp, _) = ImageEngine.decodeSafely(saf, uri, 2048)
        val targets = listOf(
            "mipmap-mdpi/ic_launcher.png" to 48,
            "mipmap-hdpi/ic_launcher.png" to 72,
            "mipmap-xhdpi/ic_launcher.png" to 96,
            "mipmap-xxhdpi/ic_launcher.png" to 144,
            "mipmap-xxxhdpi/ic_launcher.png" to 192,
            "playstore-icon-512.png" to 512
        )
        val files = mutableListOf<GeneratedFile>()
        try {
            targets.forEach { (relPath, sz) ->
                val raw = cropCenterAspectAndResize(bmp, sz, sz)
                val finalBmp = if (rounded) applyCircleMask(raw) else raw
                try {
                    val out = saf.createOutputFile(relPath.replace('/', '_'))
                    out.outputStream().use { finalBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    files.add(GeneratedFile(out.absolutePath, relPath.substringAfterLast('/'), "image/png", out.length(), relativePath = relPath))
                } finally {
                    if (finalBmp !== raw) raw.recycle()
                    finalBmp.recycle()
                }
            }
            return ToolExecutionResult.FileOutput(
                files = files,
                stats = listOf(StatItem("Densities", "5 + Play Store")),
                message = "Generated ${files.size} Android app icon assets"
            )
        } finally {
            if (!bmp.isRecycled) bmp.recycle()
        }
    }

    private fun applyCircleMask(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val r = min(src.width, src.height) / 2f
        c.drawCircle(src.width / 2f, src.height / 2f, r, p)
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        c.drawBitmap(src, 0f, 0f, p)
        return out
    }
}

class SocialMediaResizerTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.socialResizer
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select an image")
        val preset = request.optionString("preset", "YouTube Thumbnail")
        val (w, h) = when {
            preset.contains("1080×1080") -> 1080 to 1080
            preset.contains("1080×1350") -> 1080 to 1350
            preset.contains("1080×1920") -> 1080 to 1920
            preset.contains("1200×627") -> 1200 to 627
            preset.contains("1600×900") -> 1600 to 900
            else -> 1280 to 720
        }
        val fitPad = request.optionString("fitMode", "").startsWith("Fit")
        val (bmp, _) = ImageEngine.decodeSafely(saf, uri, 4096)
        var outBmp: Bitmap? = null
        return try {
            outBmp = if (!fitPad) {
                cropCenterAspectAndResize(bmp, w, h)
            } else {
                val res = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val c = Canvas(res)
                c.drawColor(Color.rgb(18, 22, 31))
                val scale = min(w.toFloat() / bmp.width, h.toFloat() / bmp.height)
                val dw = bmp.width * scale
                val dh = bmp.height * scale
                val dx = (w - dw) / 2f
                val dy = (h - dh) / 2f
                c.drawBitmap(bmp, null, RectF(dx, dy, dx + dw, dy + dh), Paint(Paint.FILTER_BITMAP_FLAG))
                res
            }
            val out = ImageEngine.saveBitmap(saf, outBmp, "social_${w}x${h}", "JPEG", 92)
            ToolExecutionResult.FileOutput(listOf(out), stats = listOf(StatItem("Size", "${w}×${h}")), message = "Resized to ${w}×${h}")
        } finally {
            if (outBmp != null && !outBmp.isRecycled) outBmp.recycle()
            if (!bmp.isRecycled) bmp.recycle()
        }
    }
}

class CertificateGeneratorTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.certificateGen
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val recipient = request.optionString("recipient", "Aarav Kulkarni").ifBlank { "Recipient" }
        val title = request.optionString("title", "Certificate of Achievement").ifBlank { "Certificate" }
        val reason = request.optionString("reason", "Outstanding Performance")
        val issuer = request.optionString("issuer", "Zelton Academy")
        val date = request.optionString("date", "2026-12-21")

        val w = 1600
        val h = 1120
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(253, 250, 240))
        val goldBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.rgb(217, 119, 6)
            strokeWidth = 14f
        }
        c.drawRect(36f, 36f, w - 36f, h - 36f, goldBorder)
        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.rgb(30, 41, 59)
            strokeWidth = 4f
        }
        c.drawRect(58f, 58f, w - 58f, h - 58f, innerBorder)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            textSize = 64f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = 32f
            typeface = Typeface.SANS_SERIF
            textAlign = Paint.Align.CENTER
        }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(180, 83, 9)
            textSize = 84f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            textAlign = Paint.Align.CENTER
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            textSize = 36f
            typeface = Typeface.SERIF
            textAlign = Paint.Align.CENTER
        }
        c.drawText(title.uppercase(Locale.ROOT), w / 2f, 240f, titlePaint)
        c.drawText("IS PROUDLY PRESENTED TO", w / 2f, 340f, subPaint)
        c.drawText(recipient, w / 2f, 480f, namePaint)
        c.drawLine(380f, 515f, w - 380f, 515f, goldBorder.apply { strokeWidth = 3f })
        c.drawText(reason, w / 2f, 620f, bodyPaint)
        c.drawText("Issued by $issuer  ·  $date", w / 2f, 880f, subPaint)

        val pngOut = ImageEngine.saveBitmap(saf, bmp, "certificate", "PNG", 100)
        val pdfFile = saf.createOutputFile("certificate.pdf")
        val pdf = PdfDocument()
        try {
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(842, 595, 1).create())
            page.canvas.drawBitmap(bmp, null, RectF(0f, 0f, 842f, 595f), Paint(Paint.FILTER_BITMAP_FLAG))
            pdf.finishPage(page)
            pdfFile.outputStream().use { pdf.writeTo(it) }
        } finally {
            pdf.close()
            bmp.recycle()
        }
        val pdfOut = GeneratedFile(pdfFile.absolutePath, pdfFile.name, "application/pdf", pdfFile.length())
        return ToolExecutionResult.FileOutput(
            files = listOf(pngOut, pdfOut),
            stats = listOf(StatItem("Formats", "PNG + PDF")),
            message = "Certificate PNG & PDF ready"
        )
    }
}

class ImageToGifTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.imageToGif
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uris = request.inputUris.take(50)
        if (uris.size < 2) return ToolExecutionResult.Error("Select at least 2 images to create an animated GIF")

        val fps = request.optionInt("fps", 4).coerceIn(1, 20)
        val delayMs = request.optionString("delayMs", "").trim().toIntOrNull()?.takeIf { it in 20..5000 }
        val delayCs = if (delayMs != null) (delayMs / 10).coerceIn(2, 500) else (100 / fps).coerceIn(2, 500)
        val targetW = request.optionString("widthPx", "480 px").substringBefore(' ').toIntOrNull()?.coerceIn(160, 720) ?: 480
        val fitMode = request.optionString("fitMode", "Contain White")
        val loopMode = request.optionString("loopMode", "Infinite")
        val dither = request.optionBoolean("dither", true)
        val captionEnabled = request.optionBoolean("captionEnabled", false)
        val captionText = request.optionString("captionText", "").trim()
        val captionPosition = request.optionString("captionPosition", "Top")
        val captionTheme = request.optionString("captionTheme", "White")
        val captionSize = request.optionString("captionSize", "Medium")
        val captionAlign = request.optionString("captionAlign", "Center")

        val frames = mutableListOf<Bitmap>()
        var outFile: java.io.File? = null
        return try {
            val firstBase = runCatching { saf.inspectUri(uris.first()).displayName }.getOrDefault("images")
                .substringBeforeLast('.')
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .ifBlank { "images" }

            var targetH = targetW
            uris.forEachIndexed { idx, uri ->
                onProgress((idx + 1f) / uris.size, "Processing frame ${idx + 1}/${uris.size}…")
                val (src, _) = ImageEngine.decodeSafely(saf, uri, maxDimension = 1080)
                try {
                    if (idx == 0) {
                        targetH = ((targetW.toDouble() / max(src.width, 1)) * src.height).roundToInt().coerceIn(120, 960)
                    }
                    val fitted = when {
                        fitMode.contains("Crop", ignoreCase = true) -> cropCenterAspectAndResize(src, targetW, targetH)
                        fitMode.contains("Match", ignoreCase = true) -> Bitmap.createScaledBitmap(src, targetW, targetH, true)
                        else -> {
                            val bg = if (fitMode.contains("Black", ignoreCase = true)) Color.BLACK else Color.WHITE
                            containOnCanvas(src, targetW, targetH, bg)
                        }
                    }
                    val finalFrame = if (captionEnabled && captionText.isNotEmpty()) {
                        val captioned = CaptionBoxRenderer.applyCaptionBar(
                            bitmap = fitted,
                            text = captionText,
                            position = captionPosition,
                            theme = captionTheme,
                            fontSize = captionSize,
                            align = captionAlign
                        )
                        if (captioned !== fitted && !fitted.isRecycled) fitted.recycle()
                        captioned
                    } else {
                        fitted
                    }
                    frames.add(finalFrame)
                } finally {
                    if (!src.isRecycled) src.recycle()
                }
            }
            if (frames.size < 2) return ToolExecutionResult.Error("Unable to decode at least 2 images")

            val encodeFrames = if (loopMode.equals("Boomerang", ignoreCase = true)) {
                GifCodec.buildBoomerangFrames(frames)
            } else {
                frames
            }
            val loopCount = if (loopMode.equals("Play Once", ignoreCase = true)) 1 else 0
            outFile = saf.createOutputFile("${firstBase}_slideshow.gif")
            outFile.outputStream().use {
                GifCodec.encodeAnimatedGif(
                    frames = encodeFrames,
                    delayCentiseconds = delayCs,
                    out = it,
                    dither = dither,
                    loopCount = loopCount
                )
            }
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(outFile.absolutePath, outFile.name, "image/gif", outFile.length())),
                stats = listOf(
                    StatItem("Frames", encodeFrames.size.toString()),
                    StatItem("Size", "${frames.first().width}×${frames.first().height}"),
                    StatItem("Loop", loopMode)
                ),
                message = "Created ${encodeFrames.size}-frame animated GIF (${outFile.name})"
            )
        } catch (e: kotlinx.coroutines.CancellationException) {
            outFile?.delete()
            throw e
        } catch (e: Exception) {
            outFile?.delete()
            ToolExecutionResult.Error("Image to GIF failed: ${e.message}")
        } finally {
            frames.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    private fun containOnCanvas(src: Bitmap, targetW: Int, targetH: Int, bgColor: Int): Bitmap {
        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(bgColor)
        val scale = min(targetW.toFloat() / max(src.width, 1), targetH.toFloat() / max(src.height, 1))
        val drawW = (src.width * scale).roundToInt().coerceAtLeast(1)
        val drawH = (src.height * scale).roundToInt().coerceAtLeast(1)
        val left = (targetW - drawW) / 2
        val top = (targetH - drawH) / 2
        canvas.drawBitmap(
            src,
            Rect(0, 0, src.width, src.height),
            Rect(left, top, left + drawW, top + drawH),
            Paint(Paint.FILTER_BITMAP_FLAG)
        )
        return out
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ImageExtraToolsBindModule {
    @Binds @IntoMap @StringKey("image_handwriting_preview") abstract fun b22(t: HandwritingPreviewTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_signature_creator") abstract fun b23(t: SignatureCreatorTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_id_photo") abstract fun b24(t: IdPhotoMakerTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_passport_photo") abstract fun b25(t: PassportPhotoResizerTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_dpi_calc") abstract fun b26(t: ImageDpiCalculatorTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_aspect_ratio") abstract fun b27(t: ImageAspectRatioTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_favicon_gen") abstract fun b28(t: FaviconGeneratorTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_app_icon_gen") abstract fun b29(t: AppIconGeneratorTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_social_resizer") abstract fun b30(t: SocialMediaResizerTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_certificate_gen") abstract fun b31(t: CertificateGeneratorTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_to_gif") abstract fun b32(t: ImageToGifTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object ImageExtraDescriptorsModule {
    @Provides @IntoSet fun d22(): ToolDefinition = ImageDescriptors.handwritingPreview
    @Provides @IntoSet fun d23(): ToolDefinition = ImageDescriptors.signatureCreator
    @Provides @IntoSet fun d24(): ToolDefinition = ImageDescriptors.idPhoto
    @Provides @IntoSet fun d25(): ToolDefinition = ImageDescriptors.passportPhoto
    @Provides @IntoSet fun d26(): ToolDefinition = ImageDescriptors.dpiCalc
    @Provides @IntoSet fun d27(): ToolDefinition = ImageDescriptors.aspectRatio
    @Provides @IntoSet fun d28(): ToolDefinition = ImageDescriptors.faviconGen
    @Provides @IntoSet fun d29(): ToolDefinition = ImageDescriptors.appIconGen
    @Provides @IntoSet fun d30(): ToolDefinition = ImageDescriptors.socialResizer
    @Provides @IntoSet fun d31(): ToolDefinition = ImageDescriptors.certificateGen
    @Provides @IntoSet fun d32(): ToolDefinition = ImageDescriptors.imageToGif
}
