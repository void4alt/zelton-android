package com.zelton.designsystem.color

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Pixel Honey Studio core colour tokens & gradients.
 */
val HoneyYellow = Color(0xFFFFC83D)
val GoldenAmber = Color(0xFFF5A623)
val WarmGold = Color(0xFFE9A92F)
val Caramel = Color(0xFFB87532)
val ToastedBrown = Color(0xFF81502F)
val DarkChocolate = Color(0xFF382318)
val DeepEspresso = Color(0xFF24170F)
val Cream = Color(0xFFFFF5DF)
val SoftVanilla = Color(0xFFF9E9C7)
val MutedBeige = Color(0xFFDCC69F)
val HoneyForestGreen = Color(0xFF5E8C4A)

val HoneyBrush: Brush = Brush.linearGradient(
    listOf(Color(0xFFFFE18A), Color(0xFFFFC13D), Color(0xFFE99B24))
)
val HoneyBrushVertical: Brush = Brush.verticalGradient(
    listOf(Color(0xFFFFE18A), Color(0xFFFFC13D), Color(0xFFE99B24))
)
val CaramelBrush: Brush = Brush.linearGradient(
    listOf(Color(0xFFF5C477), Color(0xFFC98946), Color(0xFF81502F))
)
val ChocolateBrush: Brush = Brush.verticalGradient(
    listOf(Color(0xFF493020), Color(0xFF24170F))
)
val HeroBrush: Brush = Brush.linearGradient(
    listOf(Color(0xFFFFF0B8), Color(0xFFFFCB4D), Color(0xFFF0A227))
)
val ZeltonBrushSoft: Brush = Brush.linearGradient(
    listOf(Caramel.copy(alpha = 0.28f), GoldenAmber.copy(alpha = 0.20f))
)

/**
 * Raw and semantic palette tokens mapped to Pixel Honey Studio (Espresso Dark + Cream Light).
 */
object ZeltonPalette {
    // Dark theme Espresso surfaces
    val ObsidianBackground = Color(0xFF1C110B)
    val ObsidianSecondary = Color(0xFF21130C)
    val ObsidianCard = Color(0xFF251710)
    val ObsidianElevated = Color(0xFF352114)
    val ObsidianHighest = Color(0xFF40291A)
    val ObsidianBorder = Color(0xFF8A6642)
    val ObsidianBorderSubtle = Color(0xFF4E3423)

    // Honey-Gold & Caramel accents
    val HoneyGold = HoneyYellow
    val HoneyGoldSoft = Color(0xFF5A3A1E)
    val HoneyGoldOnContainer = Color(0xFFFFE1A6)
    val WarmAmber = WarmGold
    val WarmAmberSoft = Color(0xFF4A3220)
    val WarmAmberOnContainer = Color(0xFFF6DFB4)
    val OnHoneyGold = DeepEspresso

    // Dark theme typography
    val DarkTextPrimary = Color(0xFFF7E8CB)
    val DarkTextSecondary = Color(0xFFD6BA8E)
    val DarkTextMuted = Color(0xFFA98C64)

    // Dark theme semantic status
    val DarkSuccess = Color(0xFF7EC876)
    val DarkSuccessContainer = Color(0xFF23381E)
    val DarkWarning = GoldenAmber
    val DarkWarningContainer = Color(0xFF4A3214)
    val DarkError = Color(0xFFFFB4AB)
    val DarkErrorContainer = Color(0xFF93000A)
    val DarkOnError = Color(0xFF690005)

    // Light theme surfaces (Warm Cream & Soft Vanilla)
    val LightBackground = Color(0xFFFFF9EC)
    val LightSecondaryBackground = Color(0xFFFFF6E3)
    val LightCard = Color(0xFFFFFAF0)
    val LightElevated = Color(0xFFF9E9C7)
    val LightHighest = Color(0xFFEFDDBB)
    val LightBorder = Color(0xFFC9A876)
    val LightBorderSubtle = Color(0xFFE8D6B4)

    // Light theme WCAG-AA accessible honey & caramel accents
    val LightHoneyGold = ToastedBrown
    val LightHoneyContainer = Color(0xFFFFE6AE)
    val LightOnHoneyContainer = DarkChocolate
    val LightWarmAmber = Caramel
    val LightAmberContainer = Color(0xFFFFEFC9)
    val LightOnAmberContainer = DarkChocolate

    // Light theme typography
    val LightTextPrimary = Color(0xFF2B1B10)
    val LightTextSecondary = Color(0xFF6F543A)
    val LightTextMuted = Color(0xFF8A6D4E)

    // Light theme semantic status
    val LightSuccess = Color(0xFF3E6E2B)
    val LightSuccessContainer = Color(0xFFE2F1DB)
    val LightWarning = ToastedBrown
    val LightWarningContainer = Color(0xFFFFE8BE)
    val LightError = Color(0xFFB3261E)
    val LightErrorContainer = Color(0xFFF9DEDC)
    val LightOnErrorContainer = Color(0xFF410E0B)
}

/**
 * Extended semantic color tokens provided alongside MaterialTheme via LocalZeltonColors.
 */
@Immutable
data class ZeltonExtendedColors(
    val isDark: Boolean,
    val border: Color,
    val borderSubtle: Color,
    val accentGradientStart: Color,
    val accentGradientEnd: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val error: Color,
    val errorContainer: Color,
    val cardElevated: Color,
    val backgroundPrimary: Color,
    val backgroundSecondary: Color,
    val surfaceCard: Color,
    val surfaceElevated: Color,
    val primaryAccent: Color,
    val onPrimaryAccent: Color,
    val secondaryAccent: Color,
    val honeyBrand: Color,
    val onHoneyBrand: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color
) {
    /**
     * Resolves an accessible foreground ink color for any surface container color,
     * ensuring dark espresso ink on light/honey surfaces and cream ink on dark surfaces.
     */
    fun contentColorFor(backgroundColor: Color): Color {
        if (backgroundColor == Color.Unspecified) return textPrimary
        return if (backgroundColor.luminance() > 0.36f) {
            ZeltonPalette.LightTextPrimary
        } else {
            ZeltonPalette.DarkTextPrimary
        }
    }
}

val DarkZeltonColorScheme: ColorScheme = darkColorScheme(
    primary = ZeltonPalette.HoneyGold,
    onPrimary = ZeltonPalette.OnHoneyGold,
    primaryContainer = ZeltonPalette.HoneyGoldSoft,
    onPrimaryContainer = ZeltonPalette.HoneyGoldOnContainer,
    secondary = ZeltonPalette.WarmAmber,
    onSecondary = ZeltonPalette.OnHoneyGold,
    secondaryContainer = ZeltonPalette.WarmAmberSoft,
    onSecondaryContainer = ZeltonPalette.WarmAmberOnContainer,
    tertiary = MutedBeige,
    onTertiary = DeepEspresso,
    tertiaryContainer = Color(0xFF3C2A1A),
    onTertiaryContainer = Color(0xFFF2E3C8),
    background = ZeltonPalette.ObsidianBackground,
    onBackground = ZeltonPalette.DarkTextPrimary,
    surface = ZeltonPalette.ObsidianCard,
    onSurface = ZeltonPalette.DarkTextPrimary,
    surfaceVariant = Color(0xFF3A2517),
    onSurfaceVariant = ZeltonPalette.DarkTextSecondary,
    surfaceContainerLowest = Color(0xFF160D08),
    surfaceContainerLow = ZeltonPalette.ObsidianSecondary,
    surfaceContainer = Color(0xFF2B1B12),
    surfaceContainerHigh = ZeltonPalette.ObsidianElevated,
    surfaceContainerHighest = ZeltonPalette.ObsidianHighest,
    outline = ZeltonPalette.ObsidianBorder,
    outlineVariant = ZeltonPalette.ObsidianBorderSubtle,
    error = ZeltonPalette.DarkError,
    onError = ZeltonPalette.DarkOnError,
    errorContainer = ZeltonPalette.DarkErrorContainer,
    onErrorContainer = ZeltonPalette.DarkError,
    inverseSurface = Cream,
    inverseOnSurface = DarkChocolate,
    inversePrimary = ToastedBrown
)

val LightZeltonColorScheme: ColorScheme = lightColorScheme(
    primary = ZeltonPalette.LightHoneyGold,
    onPrimary = Cream,
    primaryContainer = ZeltonPalette.LightHoneyContainer,
    onPrimaryContainer = ZeltonPalette.LightOnHoneyContainer,
    secondary = ZeltonPalette.LightWarmAmber,
    onSecondary = Cream,
    secondaryContainer = SoftVanilla,
    onSecondaryContainer = DarkChocolate,
    tertiary = WarmGold,
    onTertiary = DeepEspresso,
    tertiaryContainer = ZeltonPalette.LightAmberContainer,
    onTertiaryContainer = ZeltonPalette.LightOnAmberContainer,
    background = ZeltonPalette.LightBackground,
    onBackground = ZeltonPalette.LightTextPrimary,
    surface = Color(0xFFFFFDF7),
    onSurface = ZeltonPalette.LightTextPrimary,
    surfaceVariant = Color(0xFFF5E6C9),
    onSurfaceVariant = ZeltonPalette.LightTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = ZeltonPalette.LightCard,
    surfaceContainer = ZeltonPalette.LightSecondaryBackground,
    surfaceContainerHigh = ZeltonPalette.LightElevated,
    surfaceContainerHighest = ZeltonPalette.LightHighest,
    outline = ZeltonPalette.LightBorder,
    outlineVariant = ZeltonPalette.LightBorderSubtle,
    error = ZeltonPalette.LightError,
    onError = Cream,
    errorContainer = ZeltonPalette.LightErrorContainer,
    onErrorContainer = ZeltonPalette.LightOnErrorContainer,
    inverseSurface = DarkChocolate,
    inverseOnSurface = Cream,
    inversePrimary = HoneyYellow
)

val DarkZeltonExtendedColors = ZeltonExtendedColors(
    isDark = true,
    border = ZeltonPalette.ObsidianBorder,
    borderSubtle = ZeltonPalette.ObsidianBorderSubtle,
    accentGradientStart = Color(0xFFFFE18A),
    accentGradientEnd = Color(0xFFE99B24),
    success = ZeltonPalette.DarkSuccess,
    successContainer = ZeltonPalette.DarkSuccessContainer,
    warning = ZeltonPalette.DarkWarning,
    warningContainer = ZeltonPalette.DarkWarningContainer,
    error = ZeltonPalette.DarkError,
    errorContainer = ZeltonPalette.DarkErrorContainer,
    cardElevated = ZeltonPalette.ObsidianElevated,
    backgroundPrimary = ZeltonPalette.ObsidianBackground,
    backgroundSecondary = ZeltonPalette.ObsidianSecondary,
    surfaceCard = ZeltonPalette.ObsidianCard,
    surfaceElevated = ZeltonPalette.ObsidianElevated,
    primaryAccent = HoneyYellow,
    onPrimaryAccent = DeepEspresso,
    secondaryAccent = GoldenAmber,
    honeyBrand = HoneyYellow,
    onHoneyBrand = DeepEspresso,
    textPrimary = ZeltonPalette.DarkTextPrimary,
    textSecondary = ZeltonPalette.DarkTextSecondary,
    textMuted = ZeltonPalette.DarkTextMuted
)

val LightZeltonExtendedColors = ZeltonExtendedColors(
    isDark = false,
    border = ZeltonPalette.LightBorder,
    borderSubtle = ZeltonPalette.LightBorderSubtle,
    accentGradientStart = Color(0xFFFFE18A),
    accentGradientEnd = Color(0xFFE99B24),
    success = ZeltonPalette.LightSuccess,
    successContainer = ZeltonPalette.LightSuccessContainer,
    warning = ZeltonPalette.LightWarning,
    warningContainer = ZeltonPalette.LightWarningContainer,
    error = ZeltonPalette.LightError,
    errorContainer = ZeltonPalette.LightErrorContainer,
    cardElevated = ZeltonPalette.LightElevated,
    backgroundPrimary = ZeltonPalette.LightBackground,
    backgroundSecondary = ZeltonPalette.LightSecondaryBackground,
    surfaceCard = ZeltonPalette.LightCard,
    surfaceElevated = ZeltonPalette.LightElevated,
    primaryAccent = ToastedBrown,
    onPrimaryAccent = Cream,
    secondaryAccent = Caramel,
    honeyBrand = HoneyYellow,
    onHoneyBrand = DeepEspresso,
    textPrimary = ZeltonPalette.LightTextPrimary,
    textSecondary = ZeltonPalette.LightTextSecondary,
    textMuted = ZeltonPalette.LightTextMuted
)
