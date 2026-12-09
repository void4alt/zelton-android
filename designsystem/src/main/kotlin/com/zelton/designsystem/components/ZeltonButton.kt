package com.zelton.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    indicatorColor: Color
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
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(ZeltonSpacing.sm))
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * High-emphasis Honey-Gold CTA button with guaranteed dark-on-gold / white-on-amber ink contrast.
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
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = ZeltonSpacing.minTouchTarget),
        enabled = enabled && !isLoading,
        shape = ZeltonTheme.shapes.input,
        contentPadding = DefaultButtonPadding,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primaryAccent,
            contentColor = colors.onPrimaryAccent,
            disabledContainerColor = colors.primaryAccent.copy(alpha = 0.35f),
            disabledContentColor = colors.onPrimaryAccent.copy(alpha = 0.6f)
        )
    ) {
        ZeltonButtonLabelContent(
            text = text,
            leadingIcon = leadingIcon,
            isLoading = isLoading,
            indicatorColor = colors.onPrimaryAccent
        )
    }
}

/**
 * Medium-emphasis tonal surface button with Honey-Gold foreground tint.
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
            indicatorColor = colors.primaryAccent
        )
    }
}

/**
 * Outlined secondary action button with hairline border.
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
            indicatorColor = colors.textPrimary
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
            indicatorColor = contentColor
        )
    }
}
