package com.zelton.tools.gps

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.exifinterface.media.ExifInterface
import okhttp3.OkHttpClient
import org.json.JSONObject
import java.net.URLEncoder
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.tan

data class GpsStampStyle(
    val theme: String = "dark",
    val mapLayer: String = "street",
    val offlineOnlyMode: Boolean = false,
    val accuracyMeters: Float? = null,
    val showMiniMap: Boolean = true,
    val showCoords: Boolean = true,
    val showTimestamp: Boolean = true
)

object GpsStampRenderer {

    private val tileClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(3, TimeUnit.SECONDS)
            .callTimeout(4, TimeUnit.SECONDS)
            .build()
    }

    private val tileExecutor by lazy { Executors.newFixedThreadPool(4) }

    private val exifInputFormat = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss", Locale.US)
    private val displayDateFormat = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.US)

    fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return ensureMutableArgb(bitmap)
        }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) {
            bitmap.recycle()
        }
        return ensureMutableArgb(rotated)
    }

    private fun ensureMutableArgb(src: Bitmap): Bitmap {
        if (src.isMutable && src.config == Bitmap.Config.ARGB_8888) return src
        val copy = src.copy(Bitmap.Config.ARGB_8888, true)
        if (copy !== src) {
            src.recycle()
        }
        return copy
    }

    fun formatDisplayTimestamp(dateTimeOriginal: String?): String {
        val raw = dateTimeOriginal?.trim().orEmpty()
        if (raw.isNotEmpty()) {
            val parsed = runCatching {
                java.time.LocalDateTime.parse(raw, exifInputFormat)
                    .atZone(ZoneId.systemDefault())
            }.getOrNull()
            if (parsed != null) return displayDateFormat.format(parsed)
            return raw
        }
        return displayDateFormat.format(ZonedDateTime.now())
    }

    fun splitHeadlineAndAddress(placeNote: String?, latitude: Double, longitude: Double): Pair<String, String> {
        val raw = placeNote?.trim().orEmpty()
        if (raw.isEmpty()) {
            return "Tagged GPS Location" to String.format(Locale.US, "%.4f°, %.4f°", latitude, longitude)
        }
        val parts = raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size <= 3) {
            return parts.joinToString(", ") to raw
        }
        val headlineParts = parts
            .filterNot { it.matches(Regex("^\\d{4,10}$")) }
            .map { token -> token.replace(Regex("\\s+\\d{4,10}$"), "").trim() }
            .filter { it.isNotEmpty() }
        val headline = if (headlineParts.size >= 3) {
            headlineParts.takeLast(3).joinToString(", ")
        } else {
            parts.takeLast(3).joinToString(", ")
        }
        return headline to raw
    }

    fun drawLocationBanner(
        bitmap: Bitmap,
        latitude: Double,
        longitude: Double,
        altitudeMeters: Double?,
        dateTimeOriginal: String?,
        placeNote: String?,
        style: GpsStampStyle
    ) {
        val canvas = Canvas(bitmap)
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()
        val minDim = min(w, h)

        val margin = (w * 0.012f).coerceAtLeast(2f)
        val cardWidth = (w - 2f * margin).coerceAtLeast(16f)
        val refHeight = (minDim * 0.195f).coerceIn(h * 0.135f, h * 0.22f).coerceAtLeast(12f)
        val pad = (refHeight * 0.052f).coerceAtLeast(1.5f)
        val tabHeight = (refHeight * 0.25f).coerceAtLeast(5f)

        val palette = themePalette(style.theme)
        val (headline, fullAddress) = splitHeadlineAndAddress(placeNote, latitude, longitude)

        val headlineSize = (refHeight * 0.195f).coerceAtLeast(8f)
        val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.titleText
            textSize = headlineSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val infoSize = (headlineSize / 1.38f).coerceAtLeast(6.5f)
        val infoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.bodyText
            textSize = infoSize
            typeface = Typeface.DEFAULT
        }
        val rowGap = (refHeight * 0.028f).coerceAtLeast(1f)
        val iconSize = infoSize * 1.22f
        val iconGap = infoSize * 0.48f

        val estMapW = if (style.showMiniMap) ((refHeight - 2f * pad) * 1.32f).coerceAtMost(cardWidth * 0.36f) else 0f
        val estRightW = ((cardWidth - 2f * pad) - if (style.showMiniMap) estMapW + pad * 1.15f else 0f).toInt().coerceAtLeast(8)
        val estRowTextW = (estRightW - (iconSize + iconGap).toInt()).coerceAtLeast(8)
        val estAddrLayout = if (refHeight >= 28f && estRightW >= 24) {
            StaticLayout.Builder.obtain(fullAddress, 0, fullAddress.length, infoPaint, estRowTextW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.04f)
                .setMaxLines(2)
                .setEllipsize(TextUtils.TruncateAt.END)
                .build()
        } else null

        val headlineH = headlinePaint.descent() - headlinePaint.ascent()
        val lineH = infoPaint.descent() - infoPaint.ascent()
        val addrH = estAddrLayout?.height?.toFloat() ?: lineH
        val totalRowsHeight = headlineH + rowGap + addrH +
            (if (style.showCoords) rowGap + lineH else 0f) +
            (if (style.showTimestamp) rowGap + lineH else 0f)

        val cardHeight = if (estAddrLayout != null) {
            (totalRowsHeight + 2f * pad).coerceIn(h * 0.135f, h * 0.24f)
        } else {
            refHeight
        }

        val cardLeft = margin
        val cardRight = cardLeft + cardWidth
        val cardBottom = h - margin
        val cardTop = (cardBottom - cardHeight).coerceAtLeast(margin + tabHeight)
        val actualHeight = cardBottom - cardTop
        val cardRadius = (actualHeight * 0.082f).coerceAtLeast(2f)
        val tabRadius = (tabHeight * 0.30f).coerceAtLeast(2f)

        // Compute top-right tab width snugly around [folded map icon] + "GPS"
        val tabFontSize = (tabHeight * 0.56f).coerceAtLeast(5f)
        val tabPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.titleText
            textSize = tabFontSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.03f
        }
        val tabIconSize = tabHeight * 0.72f
        val tabPadH = tabHeight * 0.42f
        val tabGap = tabHeight * 0.26f
        val gpsTextWidth = tabPaint.measureText("GPS")
        val rawTabWidth = tabPadH * 2f + tabIconSize + tabGap + gpsTextWidth
        val tabWidth = rawTabWidth.coerceAtMost(cardWidth * 0.45f)
        val tabLeft = (cardRight - tabWidth).coerceAtLeast(cardLeft + cardRadius + tabRadius)
        val tabTop = cardTop - tabHeight
        val fillet = (tabRadius * 0.65f).coerceAtMost((tabLeft - cardLeft - cardRadius).coerceAtLeast(0f))

        // Unified shape path: bottom main card + seamless top-right protruding tab
        val unifiedPath = Path().apply {
            moveTo(cardLeft + cardRadius, cardTop)
            lineTo(tabLeft - fillet, cardTop)
            if (fillet > 0.5f) {
                quadTo(tabLeft, cardTop, tabLeft, cardTop - fillet)
            }
            lineTo(tabLeft, tabTop + tabRadius)
            quadTo(tabLeft, tabTop, tabLeft + tabRadius, tabTop)
            lineTo(cardRight - tabRadius, tabTop)
            quadTo(cardRight, tabTop, cardRight, tabTop + tabRadius)
            lineTo(cardRight, cardBottom - cardRadius)
            quadTo(cardRight, cardBottom, cardRight - cardRadius, cardBottom)
            lineTo(cardLeft + cardRadius, cardBottom)
            quadTo(cardLeft, cardBottom, cardLeft, cardBottom - cardRadius)
            lineTo(cardLeft, cardTop + cardRadius)
            quadTo(cardLeft, cardTop, cardLeft + cardRadius, cardTop)
            close()
        }

        canvas.drawPath(unifiedPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardBg
            this.style = Paint.Style.FILL
        })
        canvas.drawPath(unifiedPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardBorder
            this.style = Paint.Style.STROKE
            strokeWidth = (actualHeight * 0.006f).coerceAtLeast(0.8f)
        })

        // Draw top-right tab contents: [Folded 3-panel map + red pin] + "GPS"
        if (tabHeight >= 10f && tabWidth >= 24f) {
            val iconLeft = tabLeft + tabPadH
            val iconTop = tabTop + (tabHeight - tabIconSize) / 2f
            drawFoldedMapWithPinIcon(canvas, RectF(iconLeft, iconTop, iconLeft + tabIconSize, iconTop + tabIconSize))
            val textX = iconLeft + tabIconSize + tabGap
            val textCenterY = tabTop + tabHeight / 2f - (tabPaint.descent() + tabPaint.ascent()) / 2f
            canvas.drawText("GPS", textX, textCenterY, tabPaint)
        }

        // Left landscape mini-map card (~1.32 aspect ratio)
        var rightPanelX = cardLeft + pad
        if (style.showMiniMap) {
            val mapH = (actualHeight - 2f * pad).coerceAtLeast(6f)
            val mapW = (mapH * 1.32f).coerceAtMost(cardWidth * 0.36f).coerceAtLeast(8f)
            val mapRect = RectF(cardLeft + pad, cardTop + pad, cardLeft + pad + mapW, cardTop + pad + mapH)
            drawMiniMapThumbnail(
                canvas = canvas,
                rect = mapRect,
                radius = cardRadius * 0.72f,
                latitude = latitude,
                longitude = longitude,
                style = style,
                palette = palette
            )
            rightPanelX = mapRect.right + pad * 1.25f
        }

        val rightPanelWidth = ((cardRight - pad) - rightPanelX).toInt().coerceAtLeast(8)
        if (actualHeight < 28f || rightPanelWidth < 24) {
            canvas.drawRoundRect(
                RectF(rightPanelX, cardTop + pad, (cardRight - pad).coerceAtLeast(rightPanelX + 4f), cardBottom - pad),
                2f,
                2f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.bluePin }
            )
            return
        }

        // Right Panel: 4 tightly packed rows aligned to mini-map top & bottom
        val rowTextX = rightPanelX + iconSize + iconGap
        val rowTextW = (rightPanelWidth - (iconSize + iconGap).toInt()).coerceAtLeast(8)
        val addrLayout = StaticLayout.Builder.obtain(fullAddress, 0, fullAddress.length, infoPaint, rowTextW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.04f)
            .setMaxLines(2)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()

        val actualRowsH = headlineH + rowGap + addrLayout.height +
            (if (style.showCoords) rowGap + lineH else 0f) +
            (if (style.showTimestamp) rowGap + lineH else 0f)
        val extraV = ((actualHeight - 2f * pad) - actualRowsH).coerceAtLeast(0f)
        var cursorY = cardTop + pad + extraV * 0.35f
        val maxY = cardBottom - pad * 0.5f

        // Row 1: Bold Headline ("City, State, Country") — no icon
        val clippedHeadline = TextUtils.ellipsize(headline, headlinePaint, rightPanelWidth.toFloat(), TextUtils.TruncateAt.END).toString()
        canvas.drawText(clippedHeadline, rightPanelX, cursorY - headlinePaint.ascent(), headlinePaint)
        cursorY += headlineH + rowGap

        // Row 2: Blue pin + Full Address (up to 2 lines)
        if (cursorY + infoSize <= maxY) {
            drawTeardropPinIcon(
                canvas = canvas,
                cx = rightPanelX + iconSize * 0.5f,
                cy = cursorY + infoSize * 0.62f,
                radius = iconSize * 0.36f,
                fillColor = palette.bluePin,
                outlineColor = palette.bluePinDark,
                innerDotColor = palette.bluePinDark
            )
            canvas.save()
            canvas.translate(rowTextX, cursorY)
            addrLayout.draw(canvas)
            canvas.restore()
            cursorY += addrLayout.height + rowGap
        }

        // Row 3: Blue pin + "Lat %.4f°  |  Long %.4f°" (+ optional Alt)
        if (style.showCoords && cursorY + infoSize <= maxY) {
            drawTeardropPinIcon(
                canvas = canvas,
                cx = rightPanelX + iconSize * 0.5f,
                cy = cursorY + infoSize * 0.62f,
                radius = iconSize * 0.36f,
                fillColor = palette.bluePin,
                outlineColor = palette.bluePinDark,
                innerDotColor = palette.bluePinDark
            )
            val altPart = if (altitudeMeters != null && altitudeMeters.isFinite()) {
                String.format(Locale.US, "  ·  Alt %.0f m", altitudeMeters)
            } else ""
            val coordLine = String.format(Locale.US, "Lat %.4f°  |  Long %.4f°%s", latitude, longitude, altPart)
            val clippedCoord = TextUtils.ellipsize(coordLine, infoPaint, rowTextW.toFloat(), TextUtils.TruncateAt.END).toString()
            canvas.drawText(clippedCoord, rowTextX, cursorY - infoPaint.ascent(), infoPaint)
            cursorY += lineH + rowGap
        }

        // Row 4: Green calendar icon + "dd MMM yyyy, hh:mm a"
        if (style.showTimestamp && cursorY + infoSize * 0.85f <= maxY) {
            drawCalendarIcon(
                canvas = canvas,
                left = rightPanelX,
                top = cursorY + infoSize * 0.14f,
                size = iconSize,
                color = palette.greenCal
            )
            val tsLine = formatDisplayTimestamp(dateTimeOriginal)
            val clippedTs = TextUtils.ellipsize(tsLine, infoPaint, rowTextW.toFloat(), TextUtils.TruncateAt.END).toString()
            canvas.drawText(clippedTs, rowTextX, cursorY - infoPaint.ascent(), infoPaint)
        }
    }

    private fun drawFoldedMapWithPinIcon(canvas: Canvas, rect: RectF) {
        val w = rect.width()
        val h = rect.height()
        val mapTop = rect.top + h * 0.24f
        val mapBot = rect.bottom - h * 0.04f
        val fold = h * 0.10f
        val x0 = rect.left
        val x1 = rect.left + w * 0.34f
        val x2 = rect.left + w * 0.67f
        val x3 = rect.right

        // Left green panel
        val p1 = Path().apply {
            moveTo(x0, mapTop + fold)
            lineTo(x1, mapTop)
            lineTo(x1, mapBot - fold)
            lineTo(x0, mapBot)
            close()
        }
        canvas.drawPath(p1, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#4ADE80") })

        // Center blue/teal panel
        val p2 = Path().apply {
            moveTo(x1, mapTop)
            lineTo(x2, mapTop + fold)
            lineTo(x2, mapBot)
            lineTo(x1, mapBot - fold)
            close()
        }
        canvas.drawPath(p2, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#38BDF8") })

        // Right green panel
        val p3 = Path().apply {
            moveTo(x2, mapTop + fold)
            lineTo(x3, mapTop)
            lineTo(x3, mapBot - fold)
            lineTo(x2, mapBot)
            close()
        }
        canvas.drawPath(p3, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#22C55E") })

        // Subtle yellow road diagonal
        canvas.drawLine(
            x0 + w * 0.1f,
            mapBot - h * 0.14f,
            x3 - w * 0.08f,
            mapTop + h * 0.18f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FACC15")
                strokeWidth = (w * 0.09f).coerceAtLeast(1f)
                strokeCap = Paint.Cap.ROUND
            }
        )

        // Centered red teardrop GPS pin
        drawTeardropPinIcon(
            canvas = canvas,
            cx = rect.centerX(),
            cy = rect.top + h * 0.36f,
            radius = (w * 0.22f).coerceAtLeast(1.5f),
            fillColor = Color.parseColor("#EF4444"),
            outlineColor = Color.parseColor("#991B1B"),
            innerDotColor = Color.parseColor("#7F1D1D")
        )
    }

    private fun drawTeardropPinIcon(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        fillColor: Int,
        outlineColor: Int,
        innerDotColor: Int
    ) {
        val headY = cy - radius * 0.45f
        val tipY = cy + radius * 1.15f
        val pinPath = Path().apply {
            addCircle(cx, headY, radius, Path.Direction.CW)
            moveTo(cx - radius * 0.90f, headY + radius * 0.34f)
            lineTo(cx, tipY)
            lineTo(cx + radius * 0.90f, headY + radius * 0.34f)
            close()
        }
        canvas.drawPath(pinPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            this.style = Paint.Style.FILL
        })
        canvas.drawPath(pinPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
            this.style = Paint.Style.STROKE
            strokeWidth = (radius * 0.14f).coerceAtLeast(0.8f)
        })
        canvas.drawCircle(
            cx,
            headY,
            radius * 0.38f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = innerDotColor }
        )
    }

    private fun drawCalendarIcon(
        canvas: Canvas,
        left: Float,
        top: Float,
        size: Float,
        color: Int
    ) {
        val stroke = (size * 0.11f).coerceAtLeast(1f)
        val boxTop = top + size * 0.14f
        val boxRect = RectF(left + stroke * 0.5f, boxTop, left + size - stroke * 0.5f, top + size - stroke * 0.5f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.style = Paint.Style.STROKE
            strokeWidth = stroke
        }
        canvas.drawRoundRect(boxRect, size * 0.14f, size * 0.14f, paint)
        // Top header line
        val headerY = boxTop + boxRect.height() * 0.32f
        canvas.drawLine(boxRect.left, headerY, boxRect.right, headerY, paint)
        // Two top binding ticks
        val tick1X = boxRect.left + boxRect.width() * 0.28f
        val tick2X = boxRect.left + boxRect.width() * 0.72f
        canvas.drawLine(tick1X, top, tick1X, boxTop + stroke, paint)
        canvas.drawLine(tick2X, top, tick2X, boxTop + stroke, paint)
        // Mini date dots
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.style = Paint.Style.FILL
        }
        val dotR = (size * 0.065f).coerceAtLeast(0.8f)
        val y1 = headerY + boxRect.height() * 0.24f
        val y2 = headerY + boxRect.height() * 0.48f
        for (xFrac in listOf(0.28f, 0.50f, 0.72f)) {
            val dx = boxRect.left + boxRect.width() * xFrac
            canvas.drawCircle(dx, y1, dotR, dotPaint)
            canvas.drawCircle(dx, y2, dotR, dotPaint)
        }
    }

    private fun drawMiniMapThumbnail(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        latitude: Double,
        longitude: Double,
        style: GpsStampStyle,
        palette: StampPalette
    ) {
        val clipPath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        val saveCount = canvas.save()
        canvas.clipPath(clipPath)

        val tileMap = if (!style.offlineOnlyMode && style.mapLayer != "offline") {
            fetchCenteredMiniMapBitmap(latitude, longitude, style.mapLayer)
        } else null

        if (tileMap != null) {
            try {
                canvas.drawBitmap(tileMap, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
            } finally {
                tileMap.recycle()
            }
        } else {
            drawOfflineVectorRadarMap(canvas, rect, palette)
        }

        // Centered bold red teardrop GPS pin
        val cx = rect.centerX()
        val cy = rect.centerY()
        val pinR = (rect.height() * 0.185f).coerceAtLeast(3f)

        canvas.drawOval(
            RectF(cx - pinR * 0.65f, cy + pinR * 0.9f, cx + pinR * 0.65f, cy + pinR * 1.32f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(120, 0, 0, 0) }
        )

        drawTeardropPinIcon(
            canvas = canvas,
            cx = cx,
            cy = cy,
            radius = pinR,
            fillColor = palette.miniMapPinFill,
            outlineColor = palette.miniMapPinOutline,
            innerDotColor = palette.miniMapPinInner
        )

        canvas.restoreToCount(saveCount)

        if (Color.alpha(palette.miniMapBorder) > 0) {
            canvas.drawRoundRect(
                rect,
                radius,
                radius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.miniMapBorder
                    this.style = Paint.Style.STROKE
                    strokeWidth = 0.8f
                }
            )
        }
    }

    private fun drawOfflineVectorRadarMap(canvas: Canvas, rect: RectF, palette: StampPalette) {
        canvas.drawRect(rect, Paint().apply { color = palette.radarBg })
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.radarGrid
            strokeWidth = (rect.height() * 0.012f).coerceAtLeast(1f)
            style = Paint.Style.STROKE
        }
        for (i in 1 until 5) {
            val x = rect.left + rect.width() * i / 5f
            canvas.drawLine(x, rect.top, x, rect.bottom, gridPaint)
        }
        for (i in 1 until 4) {
            val y = rect.top + rect.height() * i / 4f
            canvas.drawLine(rect.left, y, rect.right, y, gridPaint)
        }
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.bluePin
            alpha = 110
            style = Paint.Style.STROKE
            strokeWidth = (rect.height() * 0.015f).coerceAtLeast(1f)
        }
        canvas.drawCircle(rect.centerX(), rect.centerY(), rect.height() * 0.24f, ringPaint)
        canvas.drawCircle(rect.centerX(), rect.centerY(), rect.height() * 0.42f, ringPaint)
    }

    fun fetchCenteredMiniMapBitmap(latitude: Double, longitude: Double, mapLayer: String): Bitmap? {
        return runCatching {
            val zoom = 16
            val n = 1 shl zoom
            val latRad = Math.toRadians(latitude.coerceIn(-85.0511, 85.0511))
            val xTileFloat = (longitude + 180.0) / 360.0 * n
            val yTileFloat = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n

            val startX = floor(xTileFloat - 1.0).toInt()
            val baseY = floor(yTileFloat).toInt()
            val fy = yTileFloat - baseY
            val startY = if (fy < 0.5) baseY - 1 else baseY

            val futures = (0..1).flatMap { dy ->
                (0..2).map { dx ->
                    val tx = (((startX + dx) % n) + n) % n
                    val ty = (startY + dy).coerceIn(0, n - 1)
                    val url = if (mapLayer == "satellite") {
                        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$zoom/$ty/$tx"
                    } else {
                        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/$zoom/$ty/$tx"
                    }
                    tileExecutor.submit(Callable { Triple(dx, dy, downloadTileBitmap(url)) })
                }
            }

            val stitched = Bitmap.createBitmap(768, 512, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(stitched)
            var loadedCount = 0

            for (fut in futures) {
                val (dx, dy, tileBmp) = fut.get(5, TimeUnit.SECONDS)
                if (tileBmp != null) {
                    loadedCount++
                    canvas.drawBitmap(tileBmp, (dx * 256).toFloat(), (dy * 256).toFloat(), null)
                    tileBmp.recycle()
                }
            }

            if (loadedCount < 6) {
                stitched.recycle()
                return null
            }

            val cropW = 320
            val cropH = 256
            val px = ((xTileFloat - startX) * 256.0).toInt()
            val py = ((yTileFloat - startY) * 256.0).toInt()
            val left = (px - cropW / 2).coerceIn(0, 768 - cropW)
            val top = (py - cropH / 2).coerceIn(0, 512 - cropH)
            val cropped = Bitmap.createBitmap(stitched, left, top, cropW, cropH)
            stitched.recycle()
            cropped
        }.getOrNull()
    }

    private fun downloadTileBitmap(url: String): Bitmap? {
        return runCatching {
            val req = okhttp3.Request.Builder()
                .url(url)
                .header("User-Agent", "ZeltonAndroid/1.0")
                .build()
            tileClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val bytes = resp.body?.bytes() ?: return null
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }.getOrNull()
    }

    fun queryNominatimReverse(latitude: Double, longitude: Double): String? {
        return runCatching {
            val latStr = URLEncoder.encode(String.format(Locale.US, "%.6f", latitude), "UTF-8")
            val lonStr = URLEncoder.encode(String.format(Locale.US, "%.6f", longitude), "UTF-8")
            val req = okhttp3.Request.Builder()
                .url("https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$latStr&lon=$lonStr")
                .header("User-Agent", "ZeltonAndroid/1.0")
                .build()
            tileClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val json = JSONObject(body)
                val addr = json.optJSONObject("address")
                if (addr != null) {
                    val street = listOf("road", "pedestrian", "footway", "path")
                        .firstNotNullOfOrNull { key -> addr.optString(key).takeIf { it.isNotBlank() } }
                    val area = listOf("neighbourhood", "suburb", "quarter", "hamlet")
                        .firstNotNullOfOrNull { key -> addr.optString(key).takeIf { it.isNotBlank() } }
                    val locality = listOf("city", "town", "village", "county")
                        .firstNotNullOfOrNull { key -> addr.optString(key).takeIf { it.isNotBlank() } }
                    val state = addr.optString("state").takeIf { it.isNotBlank() }
                    val postcode = addr.optString("postcode").takeIf { it.isNotBlank() }
                    val stateWithZip = listOfNotNull(state, postcode).joinToString(" ").takeIf { it.isNotBlank() }
                    val country = addr.optString("country").takeIf { it.isNotBlank() }
                    val parts = listOfNotNull(street, area, locality, stateWithZip, country).distinct()
                    if (parts.isNotEmpty()) return parts.joinToString(", ")
                }
                json.optString("display_name").takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    private data class StampPalette(
        val cardBg: Int,
        val cardBorder: Int,
        val titleText: Int,
        val bodyText: Int,
        val radarBg: Int,
        val radarGrid: Int,
        val miniMapBorder: Int,
        val miniMapPinFill: Int,
        val miniMapPinOutline: Int,
        val miniMapPinInner: Int,
        val bluePin: Int,
        val bluePinDark: Int,
        val greenCal: Int
    )

    private fun themePalette(theme: String): StampPalette = when (theme.lowercase(Locale.ROOT)) {
        "light" -> StampPalette(
            cardBg = Color.parseColor("#EBFFFFFF"),
            cardBorder = Color.parseColor("#240F172A"),
            titleText = Color.parseColor("#FF0F172A"),
            bodyText = Color.parseColor("#FF334155"),
            radarBg = Color.parseColor("#FFE2E8F0"),
            radarGrid = Color.parseColor("#FFCBD5E1"),
            miniMapBorder = Color.parseColor("#220F172A"),
            miniMapPinFill = Color.parseColor("#FFEF4444"),
            miniMapPinOutline = Color.parseColor("#FF991B1B"),
            miniMapPinInner = Color.parseColor("#FF111827"),
            bluePin = Color.parseColor("#FF2563EB"),
            bluePinDark = Color.parseColor("#FF0B1120"),
            greenCal = Color.parseColor("#FF16A34A")
        )
        "honey" -> StampPalette(
            cardBg = Color.parseColor("#E324170F"),
            cardBorder = Color.parseColor("#44FFC83D"),
            titleText = Color.parseColor("#FFFFF7E6"),
            bodyText = Color.parseColor("#FFFDE68A"),
            radarBg = Color.parseColor("#FF1A110B"),
            radarGrid = Color.parseColor("#FF3D291C"),
            miniMapBorder = Color.parseColor("#22FFC83D"),
            miniMapPinFill = Color.parseColor("#FFEF4444"),
            miniMapPinOutline = Color.parseColor("#FF991B1B"),
            miniMapPinInner = Color.parseColor("#FF111827"),
            bluePin = Color.parseColor("#FF3B82F6"),
            bluePinDark = Color.parseColor("#FF0B1120"),
            greenCal = Color.parseColor("#FF22C55E")
        )
        else -> StampPalette(
            cardBg = Color.parseColor("#EE050507"),
            cardBorder = Color.parseColor("#24FFFFFF"),
            titleText = Color.WHITE,
            bodyText = Color.parseColor("#FFE5E7EB"),
            radarBg = Color.parseColor("#FF0E1726"),
            radarGrid = Color.parseColor("#FF1E293B"),
            miniMapBorder = Color.parseColor("#18FFFFFF"),
            miniMapPinFill = Color.parseColor("#FFEF4444"),
            miniMapPinOutline = Color.parseColor("#FF991B1B"),
            miniMapPinInner = Color.parseColor("#FF111827"),
            bluePin = Color.parseColor("#FF3B82F6"),
            bluePinDark = Color.parseColor("#FF0B1120"),
            greenCal = Color.parseColor("#FF22C55E")
        )
    }
}
