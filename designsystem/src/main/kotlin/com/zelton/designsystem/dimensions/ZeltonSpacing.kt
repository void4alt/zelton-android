package com.zelton.designsystem.dimensions

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 4dp-grid spacing scale and layout geometry tokens for Zelton.
 */
object ZeltonSpacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 20.dp
    val xxl: Dp = 24.dp
    val xxxl: Dp = 32.dp
    val huge: Dp = 40.dp
    val massive: Dp = 48.dp

    // Explicit numeric aliases matching the 4dp scale
    val dp4: Dp = 4.dp
    val dp8: Dp = 8.dp
    val dp12: Dp = 12.dp
    val dp16: Dp = 16.dp
    val dp20: Dp = 20.dp
    val dp24: Dp = 24.dp
    val dp32: Dp = 32.dp
    val dp40: Dp = 40.dp
    val dp48: Dp = 48.dp

    // Component sizing & layout constraints
    val minTouchTarget: Dp = 48.dp
    val borderWidth: Dp = 1.dp
    val iconSm: Dp = 16.dp
    val iconMd: Dp = 20.dp
    val iconLg: Dp = 24.dp
    val compactWidthMax: Dp = 560.dp
    val settingsWidthMax: Dp = 720.dp
    val toolWidthMax: Dp = 840.dp
}

/**
 * CompositionLocal-backed spacing tokens exposed via ZeltonTheme.spacing.
 */
@Immutable
data class ZeltonSpacingValues(
    val xs: Dp = ZeltonSpacing.xs,
    val sm: Dp = ZeltonSpacing.sm,
    val md: Dp = ZeltonSpacing.md,
    val lg: Dp = ZeltonSpacing.lg,
    val xl: Dp = ZeltonSpacing.xl,
    val xxl: Dp = ZeltonSpacing.xxl,
    val xxxl: Dp = ZeltonSpacing.xxxl,
    val huge: Dp = ZeltonSpacing.huge,
    val massive: Dp = ZeltonSpacing.massive,
    val minTouchTarget: Dp = ZeltonSpacing.minTouchTarget
)

val LocalZeltonSpacing = staticCompositionLocalOf { ZeltonSpacingValues() }
