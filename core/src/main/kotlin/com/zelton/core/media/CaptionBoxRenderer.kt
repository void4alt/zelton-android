package com.zelton.core.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import kotlin.math.roundToInt

/**
 * Expands a bitmap canvas cleanly with an uncropped White or Dark caption box
 * above or below the original content using multi-line [StaticLayout] wrapping.
 */
object CaptionBoxRenderer {

    fun applyCaptionBar(
        bitmap: Bitmap,
        text: String,
        position: String = "Top",
        theme: String = "White",
        fontSize: String = "Medium",
        align: String = "Center"
    ): Bitmap {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return bitmap

        val w = bitmap.width
        val h = bitmap.height
        val isDark = theme.contains("Dark", ignoreCase = true)
        val bgColor = if (isDark) Color.parseColor("#111827") else Color.WHITE
        val textColor = if (isDark) Color.WHITE else Color.parseColor("#111827")

        val sizePx = when {
            fontSize.contains("Small", ignoreCase = true) -> (w * 0.042f).coerceAtLeast(14f)
            fontSize.contains("Large", ignoreCase = true) -> (w * 0.072f).coerceAtLeast(22f)
            else -> (w * 0.056f).coerceAtLeast(18f)
        }
        val padH = (w * 0.05f).coerceAtLeast(8f)
        val padV = (sizePx * 0.55f).coerceAtLeast(8f)
        val maxTextW = (w - 2f * padH).roundToInt().coerceAtLeast(16)

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = sizePx
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val layoutAlign = when {
            align.contains("Left", ignoreCase = true) -> Layout.Alignment.ALIGN_NORMAL
            align.contains("Right", ignoreCase = true) -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_CENTER
        }

        val layout = StaticLayout.Builder.obtain(trimmed, 0, trimmed.length, textPaint, maxTextW)
            .setAlignment(layoutAlign)
            .setLineSpacing(0f, 1.12f)
            .setIncludePad(false)
            .build()

        val barHeight = (layout.height + padV * 2f).roundToInt().coerceAtLeast(16)
        val out = Bitmap.createBitmap(w, h + barHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val isBottom = position.contains("Bottom", ignoreCase = true)
        val barTop = if (isBottom) h.toFloat() else 0f
        val imageTop = if (isBottom) 0f else barHeight.toFloat()

        canvas.drawBitmap(bitmap, 0f, imageTop, null)

        val bgPaint = Paint().apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, barTop, w.toFloat(), barTop + barHeight, bgPaint)

        canvas.save()
        canvas.translate(padH, barTop + padV)
        layout.draw(canvas)
        canvas.restore()

        return out
    }
}
