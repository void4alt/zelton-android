package com.zelton.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zelton.designsystem.color.Caramel
import com.zelton.designsystem.color.DeepEspresso
import com.zelton.designsystem.color.HeroBrush
import com.zelton.designsystem.color.HoneyBrush
import com.zelton.designsystem.color.HoneyBrushVertical
import com.zelton.designsystem.color.HoneyYellow
import com.zelton.designsystem.theme.ZeltonTheme

/**
 * Ambient Pixel Honey Studio canvas background with subtle honeycomb mesh and pollen dust.
 */
@Composable
fun ZeltonPixelBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = ZeltonTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.backgroundPrimary,
                        if (colors.isDark) Color(0xFF28180E) else Color(0xFFF9E9C7)
                    )
                )
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(HoneyYellow.copy(alpha = if (colors.isDark) 0.08f else 0.14f), Color.Transparent)
                    )
                )
        )
        HoneycombDecoration(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp),
            alpha = if (colors.isDark) 0.04f else 0.055f
        )
        PollenField(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp),
            count = 24,
            seed = 41,
            alpha = if (colors.isDark) 0.09f else 0.12f
        )
        content()
    }
}

/**
 * Glossy warm-honey hero surface card with top sheen and deep espresso framing.
 */
@Composable
fun HoneyGradientCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .shadow(
                elevation = 5.dp,
                shape = shape,
                clip = false,
                ambientColor = DeepEspresso.copy(alpha = 0.25f),
                spotColor = Caramel.copy(alpha = 0.30f)
            )
            .clip(shape)
            .background(HeroBrush)
            .border(1.5.dp, DeepEspresso.copy(alpha = 0.30f), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                        endY = 160f
                    )
                )
        )
        content()
    }
}

/**
 * Retro pixel-framed badge for category tags and status labels.
 */
@Composable
fun PixelBadge(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = HoneyYellow.copy(alpha = 0.26f),
    contentColor: Color = if (ZeltonTheme.colors.isDark) HoneyYellow else Caramel
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(container)
            .border(1.dp, contentColor.copy(alpha = 0.35f), shape)
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Section heading with honey vertical bar and optional Caramel link action.
 */
@Composable
fun PixelSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = ZeltonTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(5.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(HoneyBrushVertical)
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onAction != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (colors.isDark) HoneyYellow else Caramel
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = if (colors.isDark) HoneyYellow else Caramel,
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(15.dp)
                )
            }
        }
    }
}

/**
 * Compact square honey tile for the 4-up Quick Actions row on Home.
 */
@Composable
fun PixelQuickActionTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = ZeltonTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceCard)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(HoneyBrush)
                .border(1.dp, DeepEspresso.copy(alpha = 0.24f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = DeepEspresso,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
