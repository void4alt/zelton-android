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

    private val exifInputFormat = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss", Locale.US)
    private val displayDateFormat = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a z", Locale.US)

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

        val margin = (minDim * 0.028f).coerceAtLeast(3f)
        val cardWidth = (w - 2f * margin).coerceAtLeast(16f)
        val cardHeight = (minDim * 0.22f).coerceIn(h * 0.13f, h * 0.24f).coerceAtLeast(12f)
        val left = margin
        val bottom = h - margin
        val top = (bottom - cardHeight).coerceAtLeast(margin)
        val actualHeight = bottom - top
        val pad = (actualHeight * 0.085f).coerceAtLeast(1.5f)
        val radius = (actualHeight * 0.095f).coerceAtLeast(2f)

        val palette = themePalette(style.theme)
        val cardRect = RectF(left, top, left + cardWidth, bottom)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardBg
            this.style = Paint.Style.FILL
        }
        canvas.drawRoundRect(cardRect, radius, radius, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardBorder
            this.style = Paint.Style.STROKE
            strokeWidth = (actualHeight * 0.012f).coerceAtLeast(1f)
        }
        canvas.drawRoundRect(cardRect, radius, radius, borderPaint)

        // Left square mini-map thumbnail
        var textStartX = left + pad
        if (style.showMiniMap) {
            val mapSize = (actualHeight - 2f * pad).coerceAtMost(cardWidth * 0.34f).coerceAtLeast(6f)
            val mapRect = RectF(left + pad, top + (actualHeight - mapSize) / 2f, left + pad + mapSize, top + (actualHeight + mapSize) / 2f)
            drawMiniMapThumbnail(
                canvas = canvas,
                rect = mapRect,
                radius = radius * 0.72f,
                latitude = latitude,
                longitude = longitude,
                style = style,
                palette = palette
            )
            textStartX = mapRect.right + pad * 1.1f
        }

        val textWidth = ((left + cardWidth - pad) - textStartX).toInt().coerceAtLeast(8)
        if (actualHeight < 28f || textWidth < 20) {
            // Ultra-tiny bitmap fallback: draw crisp accent bar so banner pixels clearly render without clipped text
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.badgeText }
            canvas.drawRoundRect(
                RectF(textStartX, top + pad, (left + cardWidth - pad).coerceAtLeast(textStartX + 4f), bottom - pad),
                2f,
                2f,
                barPaint
            )
            return
        }

        // Right info panel
        var cursorY = top + pad * 0.85f
        val badgeTextSize = (actualHeight * 0.095f).coerceAtLeast(7f)
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.badgeText
            textSize = badgeTextSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.05f
        }
        val badgeLabel = "ZELTON GPS"
        val badgeTextW = badgeTextPaint.measureText(badgeLabel)
        val badgePadH = badgeTextSize * 0.55f
        val badgePadV = badgeTextSize * 0.28f
        val badgeH = badgeTextSize + badgePadV * 2f
        val badgeRect = RectF(textStartX, cursorY, (textStartX + badgeTextW + badgePadH * 2f).coerceAtMost(left + cardWidth - pad), cursorY + badgeH)
        canvas.drawRoundRect(
            badgeRect,
            badgeH * 0.35f,
            badgeH * 0.35f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.badgeBg }
        )
        val badgeBaseline = badgeRect.top + badgePadV - badgeTextPaint.ascent() * 0.88f
        canvas.drawText(badgeLabel, badgeRect.left + badgePadH, badgeBaseline.coerceAtMost(badgeRect.bottom - 1f), badgeTextPaint)
        cursorY = badgeRect.bottom + actualHeight * 0.035f

        // Place / Address (up to 2 lines)
        val placeText = placeNote?.trim()?.takeIf { it.isNotEmpty() } ?: "Tagged GPS Location"
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.titleText
            textSize = (actualHeight * 0.145f).coerceAtLeast(8f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titleLayout = StaticLayout.Builder.obtain(placeText, 0, placeText.length, titlePaint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.02f)
            .setMaxLines(2)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
        canvas.save()
        canvas.translate(textStartX, cursorY)
        titleLayout.draw(canvas)
        canvas.restore()
        cursorY += titleLayout.height + actualHeight * 0.025f

        val bodySize = (actualHeight * 0.105f).coerceAtLeast(7f)
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.bodyText
            textSize = bodySize
            typeface = Typeface.MONOSPACE
        }

        val subSize = (actualHeight * 0.095f).coerceAtLeast(6.5f)
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.mutedText
            textSize = subSize
            typeface = Typeface.DEFAULT
        }

        if (style.showCoords && cursorY + bodySize < bottom - pad) {
            val coordLine = String.format(Locale.US, "Lat %.6f°  Long %.6f°", latitude, longitude)
            val clippedCoord = TextUtils.ellipsize(coordLine, bodyPaint, textWidth.toFloat(), TextUtils.TruncateAt.END).toString()
            canvas.drawText(clippedCoord, textStartX, cursorY - bodyPaint.ascent(), bodyPaint)
            cursorY += (bodyPaint.descent() - bodyPaint.ascent()) + actualHeight * 0.018f

            if (cursorY + subSize < bottom - pad) {
                val dmsLine = "${GpsGeodesy.toDms(latitude, true)}  ${GpsGeodesy.toDms(longitude, false)}"
                val altAccParts = buildList {
                    if (altitudeMeters != null && altitudeMeters.isFinite()) {
                        add(String.format(Locale.US, "Alt %.0f m", altitudeMeters))
                    }
                    if (style.accuracyMeters != null && style.accuracyMeters.isFinite()) {
                        add("±${style.accuracyMeters.toInt()} m")
                    }
                }
                val detailLine = if (altAccParts.isNotEmpty()) "$dmsLine · ${altAccParts.joinToString(" · ")}" else dmsLine
                val clippedDetail = TextUtils.ellipsize(detailLine, subPaint, textWidth.toFloat(), TextUtils.TruncateAt.END).toString()
                canvas.drawText(clippedDetail, textStartX, cursorY - subPaint.ascent(), subPaint)
                cursorY += (subPaint.descent() - subPaint.ascent()) + actualHeight * 0.018f
            }
        } else if ((altitudeMeters != null || style.accuracyMeters != null) && cursorY + subSize < bottom - pad) {
            val altAccParts = buildList {
                if (altitudeMeters != null && altitudeMeters.isFinite()) {
                    add(String.format(Locale.US, "Alt %.0f m", altitudeMeters))
                }
                if (style.accuracyMeters != null && style.accuracyMeters.isFinite()) {
                    add("±${style.accuracyMeters.toInt()} m")
                }
            }
            if (altAccParts.isNotEmpty()) {
                canvas.drawText(altAccParts.joinToString(" · "), textStartX, cursorY - subPaint.ascent(), subPaint)
                cursorY += (subPaint.descent() - subPaint.ascent()) + actualHeight * 0.018f
            }
        }

        if (style.showTimestamp && cursorY + subSize * 0.9f <= bottom - pad * 0.5f) {
            val tsLine = formatDisplayTimestamp(dateTimeOriginal)
            val clippedTs = TextUtils.ellipsize(tsLine, subPaint, textWidth.toFloat(), TextUtils.TruncateAt.END).toString()
            canvas.drawText(clippedTs, textStartX, cursorY - subPaint.ascent(), subPaint)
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

        // Centered teardrop GPS pin
        val cx = rect.centerX()
        val cy = rect.centerY()
        val pinR = (rect.width() * 0.135f).coerceAtLeast(3f)

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(110, 0, 0, 0)
            this.style = Paint.Style.FILL
        }
        canvas.drawOval(RectF(cx - pinR * 0.7f, cy + pinR * 0.7f, cx + pinR * 0.7f, cy + pinR * 1.15f), shadowPaint)

        val pinPath = Path().apply {
            val headCenterY = cy - pinR * 0.65f
            addCircle(cx, headCenterY, pinR, Path.Direction.CW)
            moveTo(cx - pinR * 0.88f, headCenterY + pinR * 0.35f)
            lineTo(cx, cy + pinR * 0.92f)
            lineTo(cx + pinR * 0.88f, headCenterY + pinR * 0.35f)
            close()
        }
        canvas.drawPath(pinPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.pinFill
            this.style = Paint.Style.FILL
        })
        canvas.drawPath(pinPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            this.style = Paint.Style.STROKE
            strokeWidth = (pinR * 0.18f).coerceAtLeast(1f)
        })
        canvas.drawCircle(
            cx,
            cy - pinR * 0.65f,
            pinR * 0.36f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.pinInner }
        )

        canvas.restoreToCount(saveCount)

        canvas.drawRoundRect(
            rect,
            radius,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.cardBorder
                this.style = Paint.Style.STROKE
                strokeWidth = (rect.width() * 0.018f).coerceAtLeast(1f)
            }
        )
    }

    private fun drawOfflineVectorRadarMap(canvas: Canvas, rect: RectF, palette: StampPalette) {
        canvas.drawRect(rect, Paint().apply { color = palette.radarBg })
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.radarGrid
            strokeWidth = (rect.width() * 0.012f).coerceAtLeast(1f)
            style = Paint.Style.STROKE
        }
        val cols = 4
        for (i in 1 until cols) {
            val x = rect.left + rect.width() * i / cols
            val y = rect.top + rect.height() * i / cols
            canvas.drawLine(x, rect.top, x, rect.bottom, gridPaint)
            canvas.drawLine(rect.left, y, rect.right, y, gridPaint)
        }
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.badgeText
            alpha = 90
            style = Paint.Style.STROKE
            strokeWidth = (rect.width() * 0.014f).coerceAtLeast(1f)
        }
        canvas.drawCircle(rect.centerX(), rect.centerY(), rect.width() * 0.24f, ringPaint)
        canvas.drawCircle(rect.centerX(), rect.centerY(), rect.width() * 0.40f, ringPaint)
    }

    private fun fetchCenteredMiniMapBitmap(latitude: Double, longitude: Double, mapLayer: String): Bitmap? {
        return runCatching {
            val zoom = 15
            val n = 1 shl zoom
            val latRad = Math.toRadians(latitude.coerceIn(-85.0511, 85.0511))
            val xTileFloat = (longitude + 180.0) / 360.0 * n
            val yTileFloat = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n

            val baseX = floor(xTileFloat).toInt()
            val baseY = floor(yTileFloat).toInt()
            val fx = xTileFloat - baseX
            val fy = yTileFloat - baseY

            val startX = if (fx < 0.5) baseX - 1 else baseX
            val startY = if (fy < 0.5) baseY - 1 else baseY

            val stitched = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(stitched)
            var loadedCount = 0

            for (dy in 0..1) {
                for (dx in 0..1) {
                    val tx = (((startX + dx) % n) + n) % n
                    val ty = (startY + dy).coerceIn(0, n - 1)
                    val url = if (mapLayer == "satellite") {
                        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$zoom/$ty/$tx"
                    } else {
                        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/$zoom/$ty/$tx"
                    }
                    val tileBmp = downloadTileBitmap(url)
                    if (tileBmp != null) {
                        loadedCount++
                        canvas.drawBitmap(tileBmp, (dx * 256).toFloat(), (dy * 256).toFloat(), null)
                        tileBmp.recycle()
                    }
                }
            }

            if (loadedCount < 4) {
                stitched.recycle()
                return null
            }

            val px = ((xTileFloat - startX) * 256.0).toInt().coerceIn(128, 384)
            val py = ((yTileFloat - startY) * 256.0).toInt().coerceIn(128, 384)
            val cropped = Bitmap.createBitmap(stitched, px - 128, py - 128, 256, 256)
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
                    val locality = listOf("city", "town", "village", "county")
                        .firstNotNullOfOrNull { key -> addr.optString(key).takeIf { it.isNotBlank() } }
                    val parts = listOfNotNull(
                        addr.optString("road").takeIf { it.isNotBlank() },
                        listOf("neighbourhood", "suburb")
                            .firstNotNullOfOrNull { key -> addr.optString(key).takeIf { it.isNotBlank() } },
                        locality,
                        addr.optString("state").takeIf { it.isNotBlank() },
                        addr.optString("country").takeIf { it.isNotBlank() }
                    ).distinct()
                    if (parts.isNotEmpty()) return parts.joinToString(", ")
                }
                json.optString("display_name").takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    private data class StampPalette(
        val cardBg: Int,
        val cardBorder: Int,
        val badgeBg: Int,
        val badgeText: Int,
        val titleText: Int,
        val bodyText: Int,
        val mutedText: Int,
        val radarBg: Int,
        val radarGrid: Int,
        val pinFill: Int,
        val pinInner: Int
    )

    private fun themePalette(theme: String): StampPalette = when (theme.lowercase(Locale.ROOT)) {
        "light" -> StampPalette(
            cardBg = Color.parseColor("#E6FFFFFF"),
            cardBorder = Color.parseColor("#330F172A"),
            badgeBg = Color.parseColor("#1A0284C7"),
            badgeText = Color.parseColor("#FF0284C7"),
            titleText = Color.parseColor("#FF0F172A"),
            bodyText = Color.parseColor("#FF334155"),
            mutedText = Color.parseColor("#FF64748B"),
            radarBg = Color.parseColor("#FFE2E8F0"),
            radarGrid = Color.parseColor("#FFCBD5E1"),
            pinFill = Color.parseColor("#FFDC2626"),
            pinInner = Color.WHITE
        )
        "honey" -> StampPalette(
            cardBg = Color.parseColor("#E024170F"),
            cardBorder = Color.parseColor("#66FFC83D"),
            badgeBg = Color.parseColor("#2EFFC83D"),
            badgeText = Color.parseColor("#FFFFC83D"),
            titleText = Color.parseColor("#FFFFF7E6"),
            bodyText = Color.parseColor("#FFFDE68A"),
            mutedText = Color.parseColor("#FFD6B88D"),
            radarBg = Color.parseColor("#FF1A110B"),
            radarGrid = Color.parseColor("#FF3D291C"),
            pinFill = Color.parseColor("#FFFFC83D"),
            pinInner = Color.parseColor("#FF24170F")
        )
        else -> StampPalette(
            cardBg = Color.parseColor("#D9141822"),
            cardBorder = Color.parseColor("#44FFFFFF"),
            badgeBg = Color.parseColor("#2638BDF8"),
            badgeText = Color.parseColor("#FF38BDF8"),
            titleText = Color.WHITE,
            bodyText = Color.parseColor("#FFE2E8F0"),
            mutedText = Color.parseColor("#FF94A3B8"),
            radarBg = Color.parseColor("#FF0E1726"),
            radarGrid = Color.parseColor("#FF1E293B"),
            pinFill = Color.parseColor("#FFEF4444"),
            pinInner = Color.WHITE
        )
    }
}
