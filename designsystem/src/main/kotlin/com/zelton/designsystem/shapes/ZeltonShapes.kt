package com.zelton.designsystem.shapes

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Consistent corner radius tokens for Zelton UI surfaces and controls.
 */
@Immutable
data class ZeltonShapeTokens(
    val small: RoundedCornerShape = RoundedCornerShape(10.dp),
    val input: RoundedCornerShape = RoundedCornerShape(14.dp),
    val card: RoundedCornerShape = RoundedCornerShape(18.dp),
    val large: RoundedCornerShape = RoundedCornerShape(22.dp),
    val dialog: RoundedCornerShape = RoundedCornerShape(24.dp),
    val pill: Shape = CircleShape
)

val DefaultZeltonShapes = ZeltonShapeTokens()

val LocalZeltonShapes = staticCompositionLocalOf { DefaultZeltonShapes }

/**
 * Material 3 Shapes mapping aligned with ZeltonShapeTokens.
 */
val ZeltonMaterialShapes: Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = DefaultZeltonShapes.small,
    medium = DefaultZeltonShapes.card,
    large = DefaultZeltonShapes.large,
    extraLarge = DefaultZeltonShapes.dialog
)
