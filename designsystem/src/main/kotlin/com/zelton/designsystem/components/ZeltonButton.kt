package com.zelton.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zelton.designsystem.color.DeepEspresso
import com.zelton.designsystem.color.HoneyBrush
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme

private val DefaultButtonPadding = PaddingValues(
    horizontal = ZeltonSpacing.lg,
    vertical = ZeltonSpacing.md
)

@Composable
private fun ZeltonButtonLabelContent(
    text: String,
    leadingIcon: ImageVector?,
    isLoading: Boolean,
    indicatorColor: Color,
    textColor: Color = Color.Unspecified
) {
    if (isLoading) {
        CircularProgressIndicator(
            modifier = Modifier.size(ZeltonSpacing.iconSm),
            strokeWidth = 2.dp,
            color = indicatorColor
        )
        Spacer(modifier = Modifier.width(ZeltonSpacing.sm))
    } else if (leadingIcon != null) {
        Icon(
            imageVector = leadingIcon,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(ZeltonSpacing.sm))
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = textColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * High-emphasis Honey-Gradient CTA button with DeepEspresso ink contrast.
 */
@Composable
fun ZeltonPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    isLoading: Boolean = false
) {
    val colors = ZeltonTheme.colors
    val interactive = enabled && !isLoading
    val shape = ZeltonTheme.shapes.input
    val ink = if (interactive) DeepEspresso else colors.textMuted
    val bgBrush = if (interactive) {
        HoneyBrush
    } else {
        Brush.linearGradient(listOf(colors.surfaceElevated, colors.surfaceElevated))
    }

    Row(
        modifier = modifier
            .heightIn(min = ZeltonSpacing.minTouchTarget)
            .clip(shape)
            .background(bgBrush)
            .border(
                width = 1.2.dp,
                color = if (interactive) DeepEspresso.copy(alpha = 0.28f) else colors.borderSubtle,
                shape = shape
            )
            .clickable(enabled = interactive, role = Role.Button, onClick = onClick)
            .padding(DefaultButtonPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ZeltonButtonLabelContent(
            text = text,
            leadingIcon = leadingIcon,
            isLoading = isLoading,
            indicatorColor = ink,
            textColor = ink
        )
    }
}

/**
 * Medium-emphasis tonal surface button with Honey foreground tint.
 */
@Composable
fun ZeltonSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val colors = ZeltonTheme.colors
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = ZeltonSpacing.minTouchTarget),
        enabled = enabled,
        shape = ZeltonTheme.shapes.input,
        contentPadding = DefaultButtonPadding,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = colors.surfaceElevated,
            contentColor = colors.primaryAccent
        )
    ) {
        ZeltonButtonLabelContent(
            text = text,
            leadingIcon = leadingIcon,
            isLoading = false,
            indicatorColor = colors.primaryAccent,
            textColor = colors.primaryAccent
        )
    }
}

/**
 * Outlined secondary action button with warm espresso border.
 */
@Composable
fun ZeltonOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val colors = ZeltonTheme.colors
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = ZeltonSpacing.minTouchTarget),
        enabled = enabled,
        shape = ZeltonTheme.shapes.input,
        contentPadding = DefaultButtonPadding,
        border = BorderStroke(ZeltonSpacing.borderWidth, colors.border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textPrimary)
    ) {
        ZeltonButtonLabelContent(
            text = text,
            leadingIcon = leadingIcon,
            isLoading = false,
            indicatorColor = colors.textPrimary,
            textColor = colors.textPrimary
        )
    }
}

/**
 * Low-emphasis inline text button.
 */
@Composable
fun ZeltonTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    contentColor: Color = ZeltonTheme.colors.primaryAccent
) {
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = ZeltonSpacing.minTouchTarget),
        enabled = enabled,
        shape = ZeltonTheme.shapes.small,
        colors = ButtonDefaults.textButtonColors(contentColor = contentColor)
    ) {
        ZeltonButtonLabelContent(
            text = text,
            leadingIcon = leadingIcon,
            isLoading = false,
            indicatorColor = contentColor,
            textColor = contentColor
        )
    }
}
