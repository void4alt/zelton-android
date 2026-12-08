package com.zelton.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object ZeltonPalette {
    val Charcoal = Color(0xFF0B0D12)
    val Graphite = Color(0xFF131720)
    val GraphiteElevated = Color(0xFF1B212E)
    val GraphiteHighest = Color(0xFF232B3B)
    val BorderDark = Color(0xFF2A3347)

    val ElectricViolet = Color(0xFF7C5CFF)
    val ElectricVioletSoft = Color(0xFF281F54)
    val ElectricBlue = Color(0xFF38BDF8)
    val ElectricBlueSoft = Color(0xFF12354D)

    val TextPrimaryDark = Color(0xFFF3F6FC)
    val TextSecondaryDark = Color(0xFF9CA8C2)

    val LightBg = Color(0xFFF6F7FB)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceVariant = Color(0xFFECEFF6)
    val BorderLight = Color(0xFFD8DFEC)
    val VioletLight = Color(0xFF6242F5)
    val BlueLight = Color(0xFF0284C7)
    val TextPrimaryLight = Color(0xFF0F172A)
    val TextSecondaryLight = Color(0xFF475569)

    val Success = Color(0xFF22C55E)
    val SuccessLight = Color(0xFF15803D)
    val Warning = Color(0xFFF59E0B)
    val WarningLight = Color(0xFFB45309)
    val Error = Color(0xFFEF4444)
}

@Immutable
data class ZeltonExtendedColors(
    val border: Color,
    val accentGradientStart: Color,
    val accentGradientEnd: Color,
    val success: Color,
    val warning: Color,
    val cardElevated: Color
)

val LocalZeltonColors = staticCompositionLocalOf {
    ZeltonExtendedColors(
        border = ZeltonPalette.BorderDark,
        accentGradientStart = ZeltonPalette.ElectricViolet,
        accentGradientEnd = ZeltonPalette.ElectricBlue,
        success = ZeltonPalette.Success,
        warning = ZeltonPalette.Warning,
        cardElevated = ZeltonPalette.GraphiteElevated
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = ZeltonPalette.ElectricViolet,
    onPrimary = Color.White,
    primaryContainer = ZeltonPalette.ElectricVioletSoft,
    onPrimaryContainer = Color(0xFFE0D7FF),
    secondary = ZeltonPalette.ElectricBlue,
    onSecondary = Color(0xFF031926),
    secondaryContainer = ZeltonPalette.ElectricBlueSoft,
    onSecondaryContainer = Color(0xFFC5EBFE),
    background = ZeltonPalette.Charcoal,
    onBackground = ZeltonPalette.TextPrimaryDark,
    surface = ZeltonPalette.Graphite,
    onSurface = ZeltonPalette.TextPrimaryDark,
    surfaceVariant = ZeltonPalette.GraphiteElevated,
    onSurfaceVariant = ZeltonPalette.TextSecondaryDark,
    outline = ZeltonPalette.BorderDark,
    error = ZeltonPalette.Error,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = ZeltonPalette.VioletLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = ZeltonPalette.BlueLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF082F49),
    background = ZeltonPalette.LightBg,
    onBackground = ZeltonPalette.TextPrimaryLight,
    surface = ZeltonPalette.LightSurface,
    onSurface = ZeltonPalette.TextPrimaryLight,
    surfaceVariant = ZeltonPalette.LightSurfaceVariant,
    onSurfaceVariant = ZeltonPalette.TextSecondaryLight,
    outline = ZeltonPalette.BorderLight,
    error = ZeltonPalette.Error,
    onError = Color.White
)

private val ZeltonTypography = Typography(
    headlineLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

private val ZeltonShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun ZeltonTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extended = if (darkTheme) {
        ZeltonExtendedColors(
            border = ZeltonPalette.BorderDark,
            accentGradientStart = ZeltonPalette.ElectricViolet,
            accentGradientEnd = ZeltonPalette.ElectricBlue,
            success = ZeltonPalette.Success,
            warning = ZeltonPalette.Warning,
            cardElevated = ZeltonPalette.GraphiteElevated
        )
    } else {
        ZeltonExtendedColors(
            border = ZeltonPalette.BorderLight,
            accentGradientStart = ZeltonPalette.VioletLight,
            accentGradientEnd = ZeltonPalette.BlueLight,
            success = ZeltonPalette.SuccessLight,
            warning = ZeltonPalette.WarningLight,
            cardElevated = ZeltonPalette.LightSurfaceVariant
        )
    }

    CompositionLocalProvider(LocalZeltonColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ZeltonTypography,
            shapes = ZeltonShapes,
            content = content
        )
    }
}
