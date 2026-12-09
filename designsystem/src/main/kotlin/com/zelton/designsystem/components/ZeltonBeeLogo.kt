package com.zelton.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zelton.designsystem.color.ZeltonPalette
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Original geometric hexagonal honeybee brand emblem rendered in Canvas.
 * Adapts stroke and cell contrast automatically for both Obsidian dark and Light themes.
 */
@Composable
fun ZeltonBeeLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    contentDescription: String? = null
) {
    val colors = ZeltonTheme.colors
    val hexFill = if (colors.isDark) ZeltonPalette.ObsidianCard else Color(0xFFFFF5D6)
    val hexStrokeBrush = Brush.linearGradient(
        colors = listOf(colors.honeyBrand, colors.accentGradientEnd)
    )
    val wingFill = if (colors.isDark) {
        ZeltonPalette.WarmAmber.copy(alpha = 0.28f)
    } else {
        ZeltonPalette.HoneyGold.copy(alpha = 0.42f)
    }
    val wingStroke = if (colors.isDark) ZeltonPalette.WarmAmber else ZeltonPalette.LightHoneyGold
    val beeBodyColor = if (colors.isDark) ZeltonPalette.HoneyGold else Color(0xFFE09B00)
    val beeStripeColor = if (colors.isDark) ZeltonPalette.ObsidianBackground else ZeltonPalette.LightTextPrimary

    val semanticModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }

    Canvas(modifier = semanticModifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val radius = min(w, h) * 0.46f

        val hexPath = Path().apply {
            for (i in 0 until 6) {
                val angleRad = (-90.0 + i * 60.0) * PI / 180.0
                val px = cx + (radius * cos(angleRad)).toFloat()
                val py = cy + (radius * sin(angleRad)).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }

        drawPath(path = hexPath, color = hexFill)
        drawPath(
            path = hexPath,
            brush = hexStrokeBrush,
            style = Stroke(width = radius * 0.13f, join = StrokeJoin.Round)
        )

        // Geometric symmetric wings
        val leftWing = Path().apply {
            moveTo(cx - radius * 0.08f, cy - radius * 0.12f)
            lineTo(cx - radius * 0.56f, cy - radius * 0.36f)
            lineTo(cx - radius * 0.48f, cy + radius * 0.04f)
            lineTo(cx - radius * 0.10f, cy + radius * 0.06f)
            close()
        }
        val rightWing = Path().apply {
            moveTo(cx + radius * 0.08f, cy - radius * 0.12f)
            lineTo(cx + radius * 0.56f, cy - radius * 0.36f)
            lineTo(cx + radius * 0.48f, cy + radius * 0.04f)
            lineTo(cx + radius * 0.10f, cy + radius * 0.06f)
            close()
        }
        drawPath(leftWing, color = wingFill)
        drawPath(leftWing, color = wingStroke, style = Stroke(width = radius * 0.06f, join = StrokeJoin.Round))
        drawPath(rightWing, color = wingFill)
        drawPath(rightWing, color = wingStroke, style = Stroke(width = radius * 0.06f, join = StrokeJoin.Round))

        // Antennae
        val antennaStroke = Stroke(width = radius * 0.07f, cap = StrokeCap.Round)
        drawLine(
            color = wingStroke,
            start = Offset(cx - radius * 0.08f, cy - radius * 0.36f),
            end = Offset(cx - radius * 0.24f, cy - radius * 0.54f),
            strokeWidth = antennaStroke.width,
            cap = StrokeCap.Round
        )
        drawLine(
            color = wingStroke,
            start = Offset(cx + radius * 0.08f, cy - radius * 0.36f),
            end = Offset(cx + radius * 0.24f, cy - radius * 0.54f),
            strokeWidth = antennaStroke.width,
            cap = StrokeCap.Round
        )

        // Head
        drawCircle(
            color = beeStripeColor,
            radius = radius * 0.13f,
            center = Offset(cx, cy - radius * 0.29f)
        )

        // Thorax + tapered geometric abdomen
        val bodyPath = Path().apply {
            moveTo(cx, cy - radius * 0.20f)
            lineTo(cx + radius * 0.22f, cy - radius * 0.04f)
            lineTo(cx + radius * 0.24f, cy + radius * 0.22f)
            lineTo(cx, cy + radius * 0.52f)
            lineTo(cx - radius * 0.24f, cy + radius * 0.22f)
            lineTo(cx - radius * 0.22f, cy - radius * 0.04f)
            close()
        }
        drawPath(path = bodyPath, color = beeBodyColor)

        // Two crisp honeybee stripes across the abdomen
        val stripeWidth = radius * 0.08f
        drawLine(
            color = beeStripeColor,
            start = Offset(cx - radius * 0.19f, cy + radius * 0.08f),
            end = Offset(cx + radius * 0.19f, cy + radius * 0.08f),
            strokeWidth = stripeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = beeStripeColor,
            start = Offset(cx - radius * 0.15f, cy + radius * 0.25f),
            end = Offset(cx + radius * 0.15f, cy + radius * 0.25f),
            strokeWidth = stripeWidth,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Backwards-compatible alias for ZeltonBeeLogoMark used by existing Navigation & Home callers.
 */
@Composable
fun ZeltonLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    ZeltonBeeLogoMark(modifier = modifier, size = size)
}

/**
 * Crisp Zelton brand lockup pairing the hexagonal honeybee emblem with the ZELTON wordmark.
 */
@Composable
fun ZeltonWordmark(
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    markSize: Dp = 36.dp
) {
    val colors = ZeltonTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ZeltonBeeLogoMark(size = markSize, contentDescription = "Zelton")
        Spacer(modifier = Modifier.width(ZeltonSpacing.sm + 2.dp))
        Column {
            Text(
                text = "ZELTON",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp
                ),
                color = colors.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
            }
        }
    }
}
