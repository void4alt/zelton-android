package com.zelton.tools.developer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

object SvgEngine {

    fun optimizeSvg(raw: String, stripScripts: Boolean = true): String {
        var s = raw
        if (stripScripts) {
            s = s.replace(Regex("<script\\b[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), "")
            s = s.replace(Regex("<foreignObject\\b[^>]*>[\\s\\S]*?</foreignObject>", RegexOption.IGNORE_CASE), "")
            s = s.replace(Regex("\\son[a-z]+\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s>]+)", RegexOption.IGNORE_CASE), "")
            s = s.replace(Regex("javascript\\s*:", RegexOption.IGNORE_CASE), "")
        }
        s = s.replace(Regex("<!--([\\s\\S]*?)-->"), "")
        s = s.replace(Regex("\\s+"), " ")
        s = s.replace(Regex(">\\s+<"), "><")
        return s.trim()
    }

    fun rasterizeToPngBitmap(svgRaw: String, outWidth: Int, outHeight: Int, bgColor: Int): Bitmap {
        val safeSvg = optimizeSvg(svgRaw, stripScripts = true)
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(safeSvg))

        var vbX = 0f
        var vbY = 0f
        var vbW = outWidth.toFloat()
        var vbH = outHeight.toFloat()
        var foundSvgRoot = false

        val bmp = Bitmap.createBitmap(outWidth.coerceIn(16, 2048), outHeight.coerceIn(16, 2048), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(bgColor)

        val paintFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val paintStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        var savedMatrix = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                val tag = parser.name.lowercase(Locale.ROOT)
                when (tag) {
                    "svg" -> {
                        foundSvgRoot = true
                        val vb = parser.getAttributeValue(null, "viewBox")
                        if (!vb.isNullOrBlank()) {
                            val parts = vb.trim().split(Regex("[,\\s]+")).mapNotNull { it.toFloatOrNull() }
                            if (parts.size == 4 && parts[2] > 0f && parts[3] > 0f) {
                                vbX = parts[0]; vbY = parts[1]; vbW = parts[2]; vbH = parts[3]
                            }
                        } else {
                            val wAttr = parseLength(parser.getAttributeValue(null, "width"))
                            val hAttr = parseLength(parser.getAttributeValue(null, "height"))
                            if (wAttr != null && wAttr > 0f) vbW = wAttr
                            if (hAttr != null && hAttr > 0f) vbH = hAttr
                        }
                        canvas.save()
                        savedMatrix = true
                        val scale = min(outWidth / max(vbW, 1f), outHeight / max(vbH, 1f))
                        val dx = (outWidth - vbW * scale) / 2f
                        val dy = (outHeight - vbH * scale) / 2f
                        canvas.translate(dx, dy)
                        canvas.scale(scale, scale)
                        canvas.translate(-vbX, -vbY)
                    }
                    "rect" -> {
                        val x = parseLength(parser.getAttributeValue(null, "x")) ?: 0f
                        val y = parseLength(parser.getAttributeValue(null, "y")) ?: 0f
                        val w = parseLength(parser.getAttributeValue(null, "width")) ?: 0f
                        val h = parseLength(parser.getAttributeValue(null, "height")) ?: 0f
                        val rx = parseLength(parser.getAttributeValue(null, "rx")) ?: 0f
                        val ry = parseLength(parser.getAttributeValue(null, "ry")) ?: rx
                        val rect = RectF(x, y, x + w, y + h)
                        drawStyledShape(canvas, parser, paintFill, paintStroke) { p ->
                            if (rx > 0f || ry > 0f) canvas.drawRoundRect(rect, rx, ry, p) else canvas.drawRect(rect, p)
                        }
                    }
                    "circle" -> {
                        val cx = parseLength(parser.getAttributeValue(null, "cx")) ?: 0f
                        val cy = parseLength(parser.getAttributeValue(null, "cy")) ?: 0f
                        val r = parseLength(parser.getAttributeValue(null, "r")) ?: 0f
                        drawStyledShape(canvas, parser, paintFill, paintStroke) { p ->
                            canvas.drawCircle(cx, cy, r, p)
                        }
                    }
                    "ellipse" -> {
                        val cx = parseLength(parser.getAttributeValue(null, "cx")) ?: 0f
                        val cy = parseLength(parser.getAttributeValue(null, "cy")) ?: 0f
                        val rx = parseLength(parser.getAttributeValue(null, "rx")) ?: 0f
                        val ry = parseLength(parser.getAttributeValue(null, "ry")) ?: 0f
                        val rect = RectF(cx - rx, cy - ry, cx + rx, cy + ry)
                        drawStyledShape(canvas, parser, paintFill, paintStroke) { p ->
                            canvas.drawOval(rect, p)
                        }
                    }
                    "line" -> {
                        val x1 = parseLength(parser.getAttributeValue(null, "x1")) ?: 0f
                        val y1 = parseLength(parser.getAttributeValue(null, "y1")) ?: 0f
                        val x2 = parseLength(parser.getAttributeValue(null, "x2")) ?: 0f
                        val y2 = parseLength(parser.getAttributeValue(null, "y2")) ?: 0f
                        configureStroke(parser, paintStroke)
                        if (paintStroke.color != Color.TRANSPARENT) {
                            canvas.drawLine(x1, y1, x2, y2, paintStroke)
                        }
                    }
                    "polygon", "polyline" -> {
                        val ptsStr = parser.getAttributeValue(null, "points").orEmpty()
                        val nums = Regex("[-+]?(?:\\d+\\.?\\d*|\\.\\d+)").findAll(ptsStr).mapNotNull { it.value.toFloatOrNull() }.toList()
                        if (nums.size >= 4) {
                            val path = Path()
                            path.moveTo(nums[0], nums[1])
                            var idx = 2
                            while (idx + 1 < nums.size) {
                                path.lineTo(nums[idx], nums[idx + 1])
                                idx += 2
                            }
                            if (tag == "polygon") path.close()
                            drawStyledShape(canvas, parser, paintFill, paintStroke) { p ->
                                canvas.drawPath(path, p)
                            }
                        }
                    }
                    "path" -> {
                        val d = parser.getAttributeValue(null, "d").orEmpty()
                        if (d.isNotBlank()) {
                            val path = parseSvgPath(d)
                            drawStyledShape(canvas, parser, paintFill, paintStroke) { p ->
                                canvas.drawPath(path, p)
                            }
                        }
                    }
                    "text" -> {
                        val x = parseLength(parser.getAttributeValue(null, "x")) ?: 0f
                        val y = parseLength(parser.getAttributeValue(null, "y")) ?: 20f
                        val fs = parseLength(parser.getAttributeValue(null, "font-size")) ?: 16f
                        val fill = parseSvgColor(parser.getAttributeValue(null, "fill"), Color.BLACK)
                        val textContent = runCatching { parser.nextText() }.getOrDefault("")
                        if (textContent.isNotEmpty()) {
                            paintFill.color = fill
                            paintFill.textSize = fs
                            canvas.drawText(textContent, x, y, paintFill)
                        }
                    }
                }
            }
            event = parser.next()
        }
        if (savedMatrix) canvas.restore()
        if (!foundSvgRoot) {
            bmp.recycle()
            throw IllegalArgumentException("Input is missing an <svg> root element")
        }
        return bmp
    }

    private inline fun drawStyledShape(
        canvas: Canvas,
        parser: XmlPullParser,
        paintFill: Paint,
        paintStroke: Paint,
        drawFn: (Paint) -> Unit
    ) {
        val fillAttr = parser.getAttributeValue(null, "fill")
        val opacity = parser.getAttributeValue(null, "opacity")?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 1f
        val fillColor = parseSvgColor(fillAttr, defaultColor = Color.BLACK)
        if (fillColor != Color.TRANSPARENT) {
            paintFill.color = fillColor
            paintFill.alpha = ((Color.alpha(fillColor)) * opacity).toInt().coerceIn(0, 255)
            drawFn(paintFill)
        }
        configureStroke(parser, paintStroke, opacity)
        if (paintStroke.color != Color.TRANSPARENT && paintStroke.strokeWidth > 0f) {
            drawFn(paintStroke)
        }
    }

    private fun configureStroke(parser: XmlPullParser, paintStroke: Paint, opacity: Float = 1f) {
        val strokeAttr = parser.getAttributeValue(null, "stroke")
        val strokeColor = parseSvgColor(strokeAttr, defaultColor = Color.TRANSPARENT)
        val sw = parseLength(parser.getAttributeValue(null, "stroke-width")) ?: if (strokeColor != Color.TRANSPARENT) 1f else 0f
        paintStroke.color = strokeColor
        paintStroke.alpha = ((Color.alpha(strokeColor)) * opacity).toInt().coerceIn(0, 255)
        paintStroke.strokeWidth = sw
    }

    private fun parseLength(raw: String?): Float? {
        if (raw.isNullOrBlank()) return null
        return raw.trim().removeSuffix("px").removeSuffix("pt").toFloatOrNull()
    }

    private fun parseSvgColor(raw: String?, defaultColor: Int): Int {
        if (raw.isNullOrBlank()) return defaultColor
        val s = raw.trim().lowercase(Locale.ROOT)
        if (s == "none" || s == "transparent") return Color.TRANSPARENT
        if (s.startsWith("#")) {
            val hex = s.substring(1)
            val normalized = if (hex.length == 3) {
                "${hex[0]}${hex[0]}${hex[1]}${hex[1]}${hex[2]}${hex[2]}"
            } else hex
            return runCatching { Color.parseColor("#$normalized") }.getOrDefault(defaultColor)
        }
        return when (s) {
            "black" -> Color.BLACK
            "white" -> Color.WHITE
            "red" -> Color.RED
            "green" -> Color.rgb(0, 128, 0)
            "blue" -> Color.BLUE
            "yellow" -> Color.YELLOW
            "orange" -> Color.rgb(255, 165, 0)
            "amber", "gold" -> Color.rgb(245, 158, 11)
            "gray", "grey" -> Color.GRAY
            "cyan" -> Color.CYAN
            "magenta" -> Color.MAGENTA
            else -> runCatching { Color.parseColor(s) }.getOrDefault(defaultColor)
        }
    }

    fun parseSvgPath(d: String): Path {
        val path = Path()
        val tokens = Regex("([MmLlHhVvCcSsQqTtAaZz])|([-+]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][-+]?\\d+)?)")
            .findAll(d).map { it.value }.toList()
        var idx = 0
        var cmd = 'M'
        var cx = 0f; var cy = 0f
        var sx = 0f; var sy = 0f
        var lastCpX = 0f; var lastCpY = 0f

        fun nextFloat(): Float = tokens[idx++].toFloat()
        fun hasNum(): Boolean = idx < tokens.size && tokens[idx][0].let { it.isDigit() || it == '-' || it == '+' || it == '.' }

        while (idx < tokens.size) {
            val tok = tokens[idx]
            if (tok.length == 1 && tok[0].isLetter()) {
                cmd = tok[0]
                idx++
                if (cmd == 'Z' || cmd == 'z') {
                    path.close()
                    cx = sx; cy = sy
                    continue
                }
            }
            when (cmd) {
                'M', 'm' -> {
                    val x = nextFloat() + if (cmd == 'm') cx else 0f
                    val y = nextFloat() + if (cmd == 'm') cy else 0f
                    path.moveTo(x, y)
                    cx = x; cy = y; sx = x; sy = y
                    cmd = if (cmd == 'm') 'l' else 'L'
                }
                'L', 'l' -> {
                    val x = nextFloat() + if (cmd == 'l') cx else 0f
                    val y = nextFloat() + if (cmd == 'l') cy else 0f
                    path.lineTo(x, y)
                    cx = x; cy = y
                }
                'H', 'h' -> {
                    val x = nextFloat() + if (cmd == 'h') cx else 0f
                    path.lineTo(x, cy)
                    cx = x
                }
                'V', 'v' -> {
                    val y = nextFloat() + if (cmd == 'v') cy else 0f
                    path.lineTo(cx, y)
                    cy = y
                }
                'C', 'c' -> {
                    val rel = cmd == 'c'
                    val x1 = nextFloat() + if (rel) cx else 0f
                    val y1 = nextFloat() + if (rel) cy else 0f
                    val x2 = nextFloat() + if (rel) cx else 0f
                    val y2 = nextFloat() + if (rel) cy else 0f
                    val x = nextFloat() + if (rel) cx else 0f
                    val y = nextFloat() + if (rel) cy else 0f
                    path.cubicTo(x1, y1, x2, y2, x, y)
                    lastCpX = x2; lastCpY = y2; cx = x; cy = y
                }
                'S', 's' -> {
                    val rel = cmd == 's'
                    val x1 = 2 * cx - lastCpX
                    val y1 = 2 * cy - lastCpY
                    val x2 = nextFloat() + if (rel) cx else 0f
                    val y2 = nextFloat() + if (rel) cy else 0f
                    val x = nextFloat() + if (rel) cx else 0f
                    val y = nextFloat() + if (rel) cy else 0f
                    path.cubicTo(x1, y1, x2, y2, x, y)
                    lastCpX = x2; lastCpY = y2; cx = x; cy = y
                }
                'Q', 'q' -> {
                    val rel = cmd == 'q'
                    val x1 = nextFloat() + if (rel) cx else 0f
                    val y1 = nextFloat() + if (rel) cy else 0f
                    val x = nextFloat() + if (rel) cx else 0f
                    val y = nextFloat() + if (rel) cy else 0f
                    path.quadTo(x1, y1, x, y)
                    lastCpX = x1; lastCpY = y1; cx = x; cy = y
                }
                'A', 'a' -> {
                    // Advance past arc params and approximate with lineTo endpoint for lightweight safety
                    val rel = cmd == 'a'
                    nextFloat(); nextFloat(); nextFloat(); nextFloat(); nextFloat()
                    val x = nextFloat() + if (rel) cx else 0f
                    val y = nextFloat() + if (rel) cy else 0f
                    path.lineTo(x, y)
                    cx = x; cy = y
                }
                else -> if (hasNum()) idx++ else idx++
            }
        }
        return path
    }
}
