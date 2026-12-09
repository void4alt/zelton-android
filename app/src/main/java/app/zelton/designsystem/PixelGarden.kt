package app.zelton.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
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

@Composable
fun HoneyMeadow(modifier: Modifier = Modifier, alpha: Float = 0.9f) {
    Canvas(modifier) {
        val unit = minOf(size.width, size.height) / 14f
        fun block(x: Int, y: Int, color: Color) {
            drawRect(
                color = color,
                topLeft = Offset(x * unit, y * unit),
                size = Size(unit, unit)
            )
        }
        val stem = Color(0xFF8AA352).copy(alpha = alpha)
        val petals = HoneyYellow.copy(alpha = alpha)
        val center = Caramel.copy(alpha = alpha)
        val daisy = Cream.copy(alpha = alpha)

        block(1, 6, stem); block(1, 7, stem); block(1, 8, stem)
        block(0, 5, petals); block(1, 5, petals); block(2, 5, petals)
        block(1, 4, petals); block(1, 6, petals); block(1, 5, center)

        block(6, 7, stem); block(6, 8, stem)
        block(5, 6, daisy); block(6, 6, daisy); block(7, 6, daisy)
        block(6, 5, daisy); block(6, 6, center)

        block(10, 6, stem); block(10, 7, stem); block(10, 8, stem)
        block(9, 5, petals); block(10, 5, petals); block(11, 5, petals)
        block(10, 4, petals); block(10, 5, center)

        block(4, 9, stem); block(5, 9, stem)
        block(8, 9, stem); block(9, 9, stem)

        block(3, 2, HoneyYellow.copy(alpha = alpha * 0.5f))
        block(12, 3, GoldenAmber.copy(alpha = alpha * 0.45f))
        block(8, 1, GoldenAmber.copy(alpha = alpha * 0.4f))
    }
}
