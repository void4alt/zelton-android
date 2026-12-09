package com.zelton.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.zelton.designsystem.color.Caramel
import com.zelton.designsystem.color.Cream
import com.zelton.designsystem.color.GoldenAmber
import com.zelton.designsystem.color.HoneyYellow
import kotlin.random.Random

private fun DrawScope.drawPixelRows(
    rows: List<String>,
    palette: Map<Char, Color>,
    alpha: Float = 1f
) {
    if (rows.isEmpty()) return
    val cols = rows.maxOf { it.length }
    val scale = minOf(size.width / cols, size.height / rows.size)
    val origin = Offset(
        (size.width - cols * scale) / 2f,
        (size.height - rows.size * scale) / 2f
    )
    rows.forEachIndexed { y, row ->
        row.forEachIndexed { x, ch ->
            val color = palette[ch] ?: return@forEachIndexed
            drawRect(
                color = color.copy(alpha = color.alpha * alpha),
                topLeft = Offset(origin.x + x * scale, origin.y + y * scale),
                size = Size(scale, scale)
            )
        }
    }
}

private val flowerRows = listOf(
    "..p..",
    ".ppp.",
    "ppcpp",
    ".ppp.",
    "..p..",
    "..s..",
    ".ls..",
    "..s.."
)

private val daisyRows = listOf(
    "..p..",
    ".p.p.",
    "p.p.p",
    ".p.p.",
    "..p.."
)

private val sparkleRows = listOf(
    "..x..",
    "..x..",
    "xxxxx",
    "..x..",
    "..x.."
)

@Composable
fun PixelFlower(
    modifier: Modifier = Modifier,
    petal: Color = HoneyYellow,
    heart: Color = Caramel,
    foliage: Color = Color(0xFF8AA352),
    alpha: Float = 1f
) {
    Canvas(modifier) {
        drawPixelRows(
            rows = flowerRows,
            palette = mapOf('p' to petal, 'c' to heart, 's' to foliage, 'l' to foliage),
            alpha = alpha
        )
    }
}

@Composable
fun PixelDaisy(
    modifier: Modifier = Modifier,
    petal: Color = Cream,
    heart: Color = GoldenAmber,
    alpha: Float = 1f
) {
    Canvas(modifier) {
        drawPixelRows(
            rows = daisyRows,
            palette = mapOf('p' to petal),
            alpha = alpha
        )
        drawRect(
            color = heart.copy(alpha = heart.alpha * alpha),
            topLeft = Offset(size.width / 2f - size.width / 10f, size.height / 2f - size.height / 10f),
            size = Size(size.width / 5f, size.height / 5f)
        )
    }
}

@Composable
fun PixelSparkle(
    modifier: Modifier = Modifier,
    tint: Color = HoneyYellow,
    alpha: Float = 0.9f
) {
    Canvas(modifier) {
        drawPixelRows(rows = sparkleRows, palette = mapOf('x' to tint), alpha = alpha)
    }
}

@Composable
fun PollenField(
    modifier: Modifier = Modifier,
    count: Int = 16,
    seed: Int = 11,
    tint: Color = GoldenAmber,
    alpha: Float = 0.22f
) {
    Canvas(modifier) {
        val random = Random(seed)
        repeat(count) {
            val x = random.nextFloat() * size.width
            val y = random.nextFloat() * size.height
            val unit = (1.2f + random.nextFloat() * 1.7f) * density
            val weight = 0.45f + random.nextFloat() * 0.55f
            drawRect(
                color = tint.copy(alpha = alpha * weight),
                topLeft = Offset(x, y),
                size = Size(unit, unit)
            )
        }
    }
}

/**
 * Pixel garden meadow strip rendered directly above the bottom navigation bar.
 */
@Composable
fun GardenFooter(modifier: Modifier = Modifier, seed: Int = 9) {
    Canvas(modifier) {
        val u = size.height / 20f
        if (u <= 0f) return@Canvas
        fun rect(x: Float, y: Float, w: Float, h: Float, color: Color) {
            drawRect(
                color = color,
                topLeft = Offset(x * u, y * u),
                size = Size(w * u, h * u)
            )
        }
        val widthUnits = size.width / u

        rect(0f, 13f, widthUnits, 7f, Color(0xFF8FB554))
        rect(0f, 11f, widthUnits, 3f, Color(0xFFA6C766))

        val random = Random(seed)
        var blade = 0f
        while (blade < widthUnits) {
            val bladeHeight = 1f + random.nextFloat() * 2f
            rect(blade, 11f - bladeHeight, 1f, bladeHeight, Color(0xFFB7D478))
            blade += 1.5f + random.nextFloat() * 2.5f
        }

        val fence = Color(0xFFC08A4C)
        val fenceShade = Color(0xFF9A6B36)
        val fenceStart = widthUnits * 0.42f
        val fenceEnd = widthUnits * 0.92f
        var post = fenceStart
        while (post < fenceEnd) {
            rect(post, 4f, 1.4f, 9f, fence)
            rect(post + 1.4f, 4f, 0.5f, 9f, fenceShade)
            post += 7f
        }
        rect(fenceStart, 5.2f, fenceEnd - fenceStart, 1.2f, fence)
        rect(fenceStart, 8.2f, fenceEnd - fenceStart, 1.2f, fenceShade)

        fun flower(centerX: Float, petal: Color, heart: Color) {
            rect(centerX, 8f, 0.8f, 5f, Color(0xFF6F9A44))
            rect(centerX - 1.2f, 7.2f, 3.2f, 1f, petal)
            rect(centerX - 0.4f, 6.4f, 1.6f, 2.6f, petal)
            rect(centerX - 0.4f, 7.2f, 1.6f, 1f, heart)
        }

        flower(widthUnits * 0.08f, HoneyYellow, Caramel)
        flower(widthUnits * 0.19f, Cream, GoldenAmber)
        flower(widthUnits * 0.30f, HoneyYellow, Caramel)
        flower(widthUnits * 0.65f, Cream, GoldenAmber)
        flower(widthUnits * 0.79f, HoneyYellow, Caramel)
        flower(widthUnits * 0.94f, Cream, GoldenAmber)

        fun mushroom(centerX: Float) {
            rect(centerX - 1.2f, 11.1f, 2.4f, 1.1f, Color(0xFFD1604C))
            rect(centerX - 0.6f, 12.2f, 1.2f, 1.4f, Cream)
            rect(centerX - 0.8f, 11.3f, 0.5f, 0.5f, Cream)
            rect(centerX + 0.4f, 11.4f, 0.5f, 0.5f, Cream)
        }
        mushroom(widthUnits * 0.245f)
        mushroom(widthUnits * 0.72f)

        val sparkles = listOf(widthUnits * 0.37f to 3f, widthUnits * 0.58f to 2f, widthUnits * 0.87f to 3.4f)
        sparkles.forEach { (sx, sy) ->
            rect(sx, sy, 0.7f, 0.7f, GoldenAmber.copy(alpha = 0.8f))
            rect(sx - 0.5f, sy + 0.5f, 0.7f, 0.7f, HoneyYellow.copy(alpha = 0.6f))
        }
    }
}
