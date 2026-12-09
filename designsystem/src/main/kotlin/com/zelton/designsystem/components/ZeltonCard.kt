package com.zelton.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.zelton.designsystem.color.DeepEspresso
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme

/**
 * Primary Pixel Honey Studio surface card with subtle espresso elevation shadow and crisp warm border.
 */
@Composable
fun ZeltonCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    elevated: Boolean = false,
    containerColor: Color = if (elevated) ZeltonTheme.colors.surfaceElevated else ZeltonTheme.colors.surfaceCard,
    contentColor: Color = ZeltonTheme.colors.contentColorFor(containerColor),
    borderColor: Color = ZeltonTheme.colors.borderSubtle,
    shape: Shape = ZeltonTheme.shapes.card,
    contentPadding: PaddingValues = PaddingValues(ZeltonSpacing.lg),
    content: @Composable ColumnScope.() -> Unit
) {
    val border = BorderStroke(1.2.dp, borderColor)
    val cardModifier = modifier.shadow(
        elevation = 2.dp,
        shape = shape,
        clip = false,
        ambientColor = DeepEspresso.copy(alpha = 0.16f),
        spotColor = DeepEspresso.copy(alpha = 0.16f)
    )
    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = cardModifier,
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
            border = border,
            content = body
        )
    } else {
        Surface(
            modifier = cardModifier,
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
            border = border,
            content = body
        )
    }
}

/**
 * Backwards-compatible surface card wrapper preserving existing callers across feature modules.
 */
@Composable
fun ZeltonSurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    ZeltonCard(
        modifier = modifier,
        onClick = onClick,
        containerColor = containerColor,
        contentColor = ZeltonTheme.colors.contentColorFor(containerColor),
        content = content
    )
}
