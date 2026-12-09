package com.zelton.designsystem.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.zelton.designsystem.color.Cream
import com.zelton.designsystem.color.DarkChocolate
import com.zelton.designsystem.color.DeepEspresso
import com.zelton.designsystem.color.GoldenAmber
import com.zelton.designsystem.color.HoneyYellow
import com.zelton.designsystem.color.ToastedBrown
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class BeeState { IDLE, FLYING, SUCCESS, LOADING, EMPTY, ERROR, WELCOME }

private val beePalette: Map<Char, Color> = mapOf(
    'o' to DeepEspresso,
    'y' to HoneyYellow,
    'd' to GoldenAmber,
    'b' to ToastedBrown,
    'w' to Cream,
    'v' to Color(0xFFE8D3A9),
    'e' to DeepEspresso,
    'h' to Color.White,
    's' to DarkChocolate,
    'c' to Color(0xFFE9855A)
)

private val wingsUp = listOf(
    "....wwww....wwww....",
    "...wwwwww..wwwwww...",
    "...wwvwww..wwwvww...",
    "....wwww....wwww...."
)

private val wingsDown = listOf(
    ".....wwww..wwww.....",
    "....wwwwww.wwwwww...",
    "...wwvwww...wwwvww..",
    "....wwww....wwww...."
)

private fun beeSprite(state: BeeState, wingUp: Boolean, blink: Boolean): List<String> {
    val wing = if (wingUp) wingsUp else wingsDown
    val eyeRow = when {
        state == BeeState.ERROR -> "..o" + "yoyyyyyyyyyyoy" + "o.."
        blink -> "..o" + "y".repeat(14) + "o.."
        else -> "..o" + "yeyyyyyyyyyyey" + "o.."
    }
    return listOf(
        "........o..o........",
        ".......o....o......."
    ) + wing + listOf(
        "...." + "o".repeat(12) + "....",
        "...o" + "y".repeat(12) + "o...",
        "..o" + "y".repeat(14) + "o..",
        eyeRow,
        "..o" + "y".repeat(14) + "o..",
        "..o" + "b".repeat(14) + "o..",
        "..o" + "y".repeat(14) + "o..",
        "..o" + "b".repeat(14) + "o..",
        "...o" + "y".repeat(12) + "o...",
        "...." + "o".repeat(12) + "....",
        ".........oo........."
    )
}

private fun DrawScope.drawBeeSprite(rows: List<String>, scale: Float, origin: Offset, alpha: Float = 1f) {
    rows.forEachIndexed { y, row ->
        row.forEachIndexed { x, ch ->
            val color = beePalette[ch] ?: return@forEachIndexed
            drawRect(
                color = color.copy(alpha = color.alpha * alpha),
                topLeft = Offset(origin.x + x * scale, origin.y + y * scale),
                size = Size(scale, scale)
            )
        }
    }
}

/**
 * Animated pixel-art bee mascot respecting lifecycle state and reduced-motion accessibility.
 */
@Composable
fun BeeMascot(
    state: BeeState = BeeState.IDLE,
    modifier: Modifier = Modifier,
    sparkleColor: Color = HoneyYellow
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> resumed = true
                Lifecycle.Event.ON_PAUSE -> resumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val reduceMotion = remember {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    val animate = resumed && !reduceMotion

    val wings = rememberInfiniteTransition(label = "bee-wings")
    val fast = state == BeeState.FLYING || state == BeeState.LOADING || state == BeeState.WELCOME
    val wingPhase by wings.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (fast) 140 else 340, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bee-wing-phase"
    )
    val bob = rememberInfiniteTransition(label = "bee-bob")
    val bobPhase by bob.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (fast) 700 else 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bee-bob-phase"
    )
    val drift = rememberInfiniteTransition(label = "bee-drift")
    val driftPhase by drift.animateFloat(
        initialValue = 0f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bee-drift-phase"
    )
    val sparklePhase by wings.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bee-sparkle"
    )

    var blink by remember { mutableStateOf(false) }
    LaunchedEffect(animate, state) {
        blink = false
        if (!animate || state != BeeState.IDLE) return@LaunchedEffect
        while (true) {
            delay(2600L + Random.nextLong(0, 1800))
            blink = true
            delay(130L)
            blink = false
        }
    }

    val welcome = remember { Animatable(1f) }
    LaunchedEffect(state, animate) {
        if (state == BeeState.WELCOME && animate) {
            welcome.snapTo(1f)
            welcome.animateTo(0f, tween(durationMillis = 700, easing = LinearOutSlowInEasing))
        } else {
            welcome.snapTo(0f)
        }
    }

    val wingUp = if (!animate) true else (wingPhase.toInt() % 2 == 0)
    val bobPx = if (animate) bobPhase.roundToInt() else 0
    val driftPx = if (animate && (state == BeeState.FLYING || state == BeeState.WELCOME)) {
        driftPhase.roundToInt() - 1
    } else 0

    Canvas(modifier) {
        val rows = beeSprite(state, wingUp, blink)
        val cols = rows.maxOf { it.length }
        val scale = minOf(size.width / cols, size.height / (rows.size + 2f))
        val baseX = (size.width - cols * scale) / 2f
        val baseY = (size.height - rows.size * scale) / 2f

        if (state == BeeState.LOADING) {
            val radius = size.minDimension * 0.34f
            val centerX = size.width / 2f
            val centerY = size.height / 2f
            val activeIndex = if (animate) wingPhase.toInt() % 6 else 0
            for (i in 0 until 6) {
                val angle = (PI / 3.0) * i - PI / 2.0
                val dotX = centerX + (cos(angle) * radius).toFloat()
                val dotY = centerY + (sin(angle) * radius).toFloat()
                val dot = scale * 1.3f
                drawRect(
                    color = HoneyYellow.copy(alpha = if (i == activeIndex) 0.95f else 0.35f),
                    topLeft = Offset(dotX - dot / 2f, dotY - dot / 2f),
                    size = Size(dot, dot)
                )
            }
            val angle = if (animate) wingPhase / 4.0 * 2.0 * PI else 0.0
            val beeX = centerX + (cos(angle) * radius * 0.72f).toFloat()
            val beeY = centerY + (sin(angle) * radius * 0.72f).toFloat()
            drawBeeSprite(rows, scale * 0.55f, Offset(beeX - cols * scale * 0.275f, beeY - rows.size * scale * 0.275f))
            return@Canvas
        }

        val originX = baseX + driftPx * scale + if (state == BeeState.WELCOME) welcome.value * scale * 7f else 0f
        val originY = baseY - bobPx * scale
        drawBeeSprite(rows, scale, Offset(originX, originY))

        if (state == BeeState.SUCCESS) {
            val unit = scale * 0.55f
            val spots = listOf(
                Offset(originX - unit * 3f, originY + unit * 2f),
                Offset(originX + cols * scale + unit * 2f, originY + unit * 4f),
                Offset(originX + unit * 2f, originY - unit * 3f)
            )
            spots.forEachIndexed { index, spot ->
                val grow = (if (animate) (sparklePhase * 2f).roundToInt().coerceAtLeast(1) else 1) * unit
                val color = if (index == 1) sparkleColor else GoldenAmber
                drawRect(color, topLeft = Offset(spot.x - grow / 2f, spot.y - unit / 2f), size = Size(grow, unit))
                drawRect(color, topLeft = Offset(spot.x - unit / 2f, spot.y - grow / 2f), size = Size(unit, grow))
            }
        }
    }
}

@Composable
fun PixelLoadingIndicator(modifier: Modifier = Modifier, label: String? = null) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        BeeMascot(state = BeeState.LOADING, modifier = Modifier.size(44.dp))
        if (label != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun HoneycombDecoration(
    modifier: Modifier = Modifier,
    color: Color = HoneyYellow,
    alpha: Float = 0.10f,
    cell: Dp = 30.dp
) {
    Canvas(modifier) {
        val radius = cell.toPx() * 0.5f
        val width = radius * 1.732f
        val height = radius * 2f
        var row = 0
        var y = -height
        while (y < size.height + height) {
            var x = if (row % 2 == 0) -width / 2f else 0f
            while (x < size.width + width) {
                drawHexagon(Offset(x, y), radius, color.copy(alpha = alpha))
                x += width
            }
            y += height * 0.75f
            row++
        }
    }
}

private fun DrawScope.drawHexagon(center: Offset, radius: Float, color: Color) {
    val path = Path()
    for (i in 0 until 6) {
        val angle = (PI / 3.0) * i
        val px = center.x + (radius * cos(angle)).toFloat()
        val py = center.y + (radius * sin(angle)).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, color, style = Stroke(width = 1.2.dp.toPx()))
}

private val honeyPotRows = listOf(
    "....oooooo....",
    "...oyyyyyyo...",
    "..oyhyyyyyyo..",
    "..oyyyyyyyyo..",
    "..oyyyyyyyyo..",
    "..oyyyyyyyyo..",
    "...oyyyyyyo...",
    "....oooooo...."
)

@Composable
fun PixelHoneyPot(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val cols = honeyPotRows.maxOf { it.length }
        val scale = minOf(size.width / cols, size.height / honeyPotRows.size.toFloat())
        val origin = Offset(
            (size.width - cols * scale) / 2f,
            (size.height - honeyPotRows.size * scale) / 2f
        )
        drawBeeSprite(honeyPotRows, scale, origin)
    }
}
