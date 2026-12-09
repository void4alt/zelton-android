package com.zelton.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.zelton.designsystem.color.DarkZeltonColorScheme
import com.zelton.designsystem.color.DarkZeltonExtendedColors
import com.zelton.designsystem.color.LightZeltonColorScheme
import com.zelton.designsystem.color.LightZeltonExtendedColors
import com.zelton.designsystem.color.ZeltonExtendedColors
import com.zelton.designsystem.dimensions.LocalZeltonSpacing
import com.zelton.designsystem.dimensions.ZeltonSpacingValues
import com.zelton.designsystem.shapes.DefaultZeltonShapes
import com.zelton.designsystem.shapes.LocalZeltonShapes
import com.zelton.designsystem.shapes.ZeltonMaterialShapes
import com.zelton.designsystem.shapes.ZeltonShapeTokens
import com.zelton.designsystem.typography.ZeltonTypography

/**
 * Theme mode preference supported directly by the design system.
 */
enum class ZeltonThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

val LocalZeltonColors = staticCompositionLocalOf { DarkZeltonExtendedColors }

/**
 * Convenience accessor for Zelton design system tokens inside a ZeltonTheme hierarchy.
 */
object ZeltonTheme {
    val colors: ZeltonExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalZeltonColors.current

    val typography: Typography
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.typography

    val shapes: ZeltonShapeTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalZeltonShapes.current

    val spacing: ZeltonSpacingValues
        @Composable
        @ReadOnlyComposable
        get() = LocalZeltonSpacing.current
}

/**
 * Root theme composable applying the Obsidian + Honey-Gold dark palette or WCAG-accessible light palette.
 */
@Composable
fun ZeltonTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkZeltonColorScheme else LightZeltonColorScheme
    val extendedColors = if (darkTheme) DarkZeltonExtendedColors else LightZeltonExtendedColors

    CompositionLocalProvider(
        LocalZeltonColors provides extendedColors,
        LocalZeltonShapes provides DefaultZeltonShapes,
        LocalZeltonSpacing provides ZeltonSpacingValues()
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ZeltonTypography,
            shapes = ZeltonMaterialShapes
        ) {
            CompositionLocalProvider(
                LocalContentColor provides colorScheme.onBackground,
                content = content
            )
        }
    }
}

/**
 * Overload resolving Dark, Light, or System theme mode directly.
 */
@Composable
fun ZeltonTheme(
    themeMode: ZeltonThemeMode,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ZeltonThemeMode.DARK -> true
        ZeltonThemeMode.LIGHT -> false
        ZeltonThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    ZeltonTheme(darkTheme = isDark, content = content)
}
