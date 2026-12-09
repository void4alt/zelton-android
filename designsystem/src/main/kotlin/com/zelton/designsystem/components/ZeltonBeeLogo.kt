package com.zelton.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zelton.designsystem.color.Caramel
import com.zelton.designsystem.color.DeepEspresso
import com.zelton.designsystem.color.HoneyBrush
import com.zelton.designsystem.color.HoneyYellow
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.designsystem.typography.SilkscreenFamily

/**
 * Pixel Honey Studio brand mark: animated pixel bee perched inside a glossy amber hexagon-warm badge.
 */
@Composable
fun ZeltonBeeLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    contentDescription: String? = null
) {
    val shape = RoundedCornerShape(size / 3f)
    val semanticModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }

    Box(
        modifier = semanticModifier
            .size(size)
            .clip(shape)
            .background(HoneyBrush)
            .border(1.5.dp, DeepEspresso.copy(alpha = 0.32f), shape),
        contentAlignment = Alignment.Center
    ) {
        BeeMascot(
            state = BeeState.IDLE,
            modifier = Modifier.size(size * 0.72f)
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
 * Crisp Pixel Honey Studio brand lockup pairing the animated pixel bee badge with Silkscreen wordmark.
 */
@Composable
fun ZeltonWordmark(
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    markSize: Dp = 42.dp
) {
    val colors = ZeltonTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ZeltonBeeLogoMark(size = markSize, contentDescription = "Zelton")
        Spacer(modifier = Modifier.width(ZeltonSpacing.md))
        Column {
            Text(
                text = "ZELTON",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = SilkscreenFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    letterSpacing = 1.sp
                ),
                color = colors.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (colors.isDark) HoneyYellow else Caramel
                )
            }
        }
    }
}
