package com.zelton.designsystem.color

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Raw and semantic color tokens for the Zelton Bee Obsidian + Honey-Gold design system.
 */
object ZeltonPalette {
    // Dark-first Obsidian surfaces
    val ObsidianBackground = Color(0xFF09090D)
    val ObsidianSecondary = Color(0xFF101116)
    val ObsidianCard = Color(0xFF151720)
    val ObsidianElevated = Color(0xFF1B1E29)
    val ObsidianHighest = Color(0xFF222634)
    val ObsidianBorder = Color(0xFF292C39)
    val ObsidianBorderSubtle = Color(0xFF1E212C)

    // Honey-Gold & Warm Amber accents
    val HoneyGold = Color(0xFFF5B82E)
    val HoneyGoldSoft = Color(0xFF33260B)
    val HoneyGoldOnContainer = Color(0xFFFFE094)
    val WarmAmber = Color(0xFFFFCA3A)
    val WarmAmberSoft = Color(0xFF362A08)
    val WarmAmberOnContainer = Color(0xFFFFE79E)
    val OnHoneyGold = Color(0xFF141108)

    // Dark theme typography
    val DarkTextPrimary = Color(0xFFF5F5FA)
    val DarkTextSecondary = Color(0xFFA1A3B4)
    val DarkTextMuted = Color(0xFF717486)

    // Dark theme semantic status
    val DarkSuccess = Color(0xFF42C99A)
    val DarkSuccessContainer = Color(0xFF103025)
    val DarkWarning = Color(0xFFF0B75A)
    val DarkWarningContainer = Color(0xFF342710)
    val DarkError = Color(0xFFF16C79)
    val DarkErrorContainer = Color(0xFF3A151B)
    val DarkOnError = Color(0xFF1A080B)

    // Light theme surfaces (warm alabaster & crisp white)
    val LightBackground = Color(0xFFF8F7F4)
    val LightSecondaryBackground = Color(0xFFF1EFEA)
    val LightCard = Color(0xFFFFFFFF)
    val LightElevated = Color(0xFFE9E6DF)
    val LightHighest = Color(0xFFDFDBD2)
    val LightBorder = Color(0xFFD9D5CC)
    val LightBorderSubtle = Color(0xFFE6E2D9)

    // Light theme WCAG-AA accessible honey accents
    val LightHoneyGold = Color(0xFF9A6300)
    val LightHoneyContainer = Color(0xFFFDE7AE)
    val LightOnHoneyContainer = Color(0xFF2B1A00)
    val LightWarmAmber = Color(0xFF7A4E00)
    val LightAmberContainer = Color(0xFFFFF0C2)
    val LightOnAmberContainer = Color(0xFF261700)

    // Light theme typography
    val LightTextPrimary = Color(0xFF14151B)
    val LightTextSecondary = Color(0xFF4A4D5E)
    val LightTextMuted = Color(0xFF66697B)

    // Light theme semantic status (WCAG AA >= 4.5:1 on light surfaces)
    val LightSuccess = Color(0xFF0E7C5B)
    val LightSuccessContainer = Color(0xFFDDF5EC)
    val LightWarning = Color(0xFF9A5B00)
    val LightWarningContainer = Color(0xFFFFF1D6)
    val LightError = Color(0xFFC42B3E)
    val LightErrorContainer = Color(0xFFFFE4E7)
    val LightOnErrorContainer = Color(0xFF400610)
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
     * ensuring dark ink on light surfaces and light ink on dark surfaces.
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
    tertiary = ZeltonPalette.DarkSuccess,
    onTertiary = ZeltonPalette.OnHoneyGold,
    tertiaryContainer = ZeltonPalette.DarkSuccessContainer,
    onTertiaryContainer = ZeltonPalette.DarkSuccess,
    background = ZeltonPalette.ObsidianBackground,
    onBackground = ZeltonPalette.DarkTextPrimary,
    surface = ZeltonPalette.ObsidianCard,
    onSurface = ZeltonPalette.DarkTextPrimary,
    surfaceVariant = ZeltonPalette.ObsidianElevated,
    onSurfaceVariant = ZeltonPalette.DarkTextSecondary,
    surfaceContainerLowest = ZeltonPalette.ObsidianBackground,
    surfaceContainerLow = ZeltonPalette.ObsidianSecondary,
    surfaceContainer = ZeltonPalette.ObsidianCard,
    surfaceContainerHigh = ZeltonPalette.ObsidianElevated,
    surfaceContainerHighest = ZeltonPalette.ObsidianHighest,
    outline = ZeltonPalette.ObsidianBorder,
    outlineVariant = ZeltonPalette.ObsidianBorderSubtle,
    error = ZeltonPalette.DarkError,
    onError = ZeltonPalette.DarkOnError,
    errorContainer = ZeltonPalette.DarkErrorContainer,
    onErrorContainer = ZeltonPalette.DarkError
)

val LightZeltonColorScheme: ColorScheme = lightColorScheme(
    primary = ZeltonPalette.LightHoneyGold,
    onPrimary = Color.White,
    primaryContainer = ZeltonPalette.LightHoneyContainer,
    onPrimaryContainer = ZeltonPalette.LightOnHoneyContainer,
    secondary = ZeltonPalette.LightWarmAmber,
    onSecondary = Color.White,
    secondaryContainer = ZeltonPalette.LightAmberContainer,
    onSecondaryContainer = ZeltonPalette.LightOnAmberContainer,
    tertiary = ZeltonPalette.LightSuccess,
    onTertiary = Color.White,
    tertiaryContainer = ZeltonPalette.LightSuccessContainer,
    onTertiaryContainer = ZeltonPalette.LightSuccess,
    background = ZeltonPalette.LightBackground,
    onBackground = ZeltonPalette.LightTextPrimary,
    surface = ZeltonPalette.LightCard,
    onSurface = ZeltonPalette.LightTextPrimary,
    surfaceVariant = ZeltonPalette.LightElevated,
    onSurfaceVariant = ZeltonPalette.LightTextSecondary,
    surfaceContainerLowest = ZeltonPalette.LightCard,
    surfaceContainerLow = ZeltonPalette.LightBackground,
    surfaceContainer = ZeltonPalette.LightSecondaryBackground,
    surfaceContainerHigh = ZeltonPalette.LightElevated,
    surfaceContainerHighest = ZeltonPalette.LightHighest,
    outline = ZeltonPalette.LightBorder,
    outlineVariant = ZeltonPalette.LightBorderSubtle,
    error = ZeltonPalette.LightError,
    onError = Color.White,
    errorContainer = ZeltonPalette.LightErrorContainer,
    onErrorContainer = ZeltonPalette.LightOnErrorContainer
)

val DarkZeltonExtendedColors = ZeltonExtendedColors(
    isDark = true,
    border = ZeltonPalette.ObsidianBorder,
    borderSubtle = ZeltonPalette.ObsidianBorderSubtle,
    accentGradientStart = ZeltonPalette.HoneyGold,
    accentGradientEnd = ZeltonPalette.WarmAmber,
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
    primaryAccent = ZeltonPalette.HoneyGold,
    onPrimaryAccent = ZeltonPalette.OnHoneyGold,
    secondaryAccent = ZeltonPalette.WarmAmber,
    honeyBrand = ZeltonPalette.HoneyGold,
    onHoneyBrand = ZeltonPalette.OnHoneyGold,
    textPrimary = ZeltonPalette.DarkTextPrimary,
    textSecondary = ZeltonPalette.DarkTextSecondary,
    textMuted = ZeltonPalette.DarkTextMuted
)

val LightZeltonExtendedColors = ZeltonExtendedColors(
    isDark = false,
    border = ZeltonPalette.LightBorder,
    borderSubtle = ZeltonPalette.LightBorderSubtle,
    accentGradientStart = Color(0xFFD99400),
    accentGradientEnd = ZeltonPalette.LightHoneyGold,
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
    primaryAccent = ZeltonPalette.LightHoneyGold,
    onPrimaryAccent = Color.White,
    secondaryAccent = ZeltonPalette.LightWarmAmber,
    honeyBrand = ZeltonPalette.HoneyGold,
    onHoneyBrand = ZeltonPalette.OnHoneyGold,
    textPrimary = ZeltonPalette.LightTextPrimary,
    textSecondary = ZeltonPalette.LightTextSecondary,
    textMuted = ZeltonPalette.LightTextMuted
)
