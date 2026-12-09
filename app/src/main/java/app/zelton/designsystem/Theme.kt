package app.zelton.designsystem

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import app.zelton.R

enum class ThemeMode { SYSTEM, DARK, LIGHT }

/* ------------------------------------------------------------------ *
 *  PIXEL HONEY STUDIO - colour tokens
 * ------------------------------------------------------------------ */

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

/* Legacy aliases kept so existing tool screens keep compiling. */
val ZeltonViolet = Caramel
val ZeltonVioletSoft = WarmGold
val ZeltonBlue = HoneyYellow
val ZeltonCyan = GoldenAmber
val ZeltonGreen = Color(0xFF5E8C4A)
val ZeltonAmber = HoneyYellow
val ZeltonRed = Color(0xFFC24A3A)
val GradientStart = Color(0xFFFFE18A)
val GradientEnd = Color(0xFFE99B24)

/* Gradients */
val HoneyBrush = Brush.linearGradient(
    listOf(Color(0xFFFFE18A), Color(0xFFFFC13D), Color(0xFFE99B24))
)
val HoneyBrushVertical = Brush.verticalGradient(
    listOf(Color(0xFFFFE18A), Color(0xFFFFC13D), Color(0xFFE99B24))
)
val CaramelBrush = Brush.linearGradient(
    listOf(Color(0xFFF5C477), Color(0xFFC98946), Color(0xFF81502F))
)
val ChocolateBrush = Brush.verticalGradient(
    listOf(Color(0xFF493020), Color(0xFF24170F))
)
val HoneyGlow = Brush.radialGradient(
    listOf(HoneyYellow.copy(alpha = 0.30f), Color.Transparent)
)
val HeroBrush = Brush.linearGradient(
    listOf(
        Color(0xFFFFF0B8),
        Color(0xFFFFCB4D),
        Color(0xFFF0A227)
    )
)

/* ------------------------------------------------------------------ *
 *  Pixel type
 * ------------------------------------------------------------------ */

val PressStartFamily = FontFamily(Font(R.font.press_start_2p))
val SilkscreenFamily = FontFamily(
    Font(R.font.silkscreen_regular, FontWeight.Normal),
    Font(R.font.silkscreen_bold, FontWeight.Bold)
)
val BodyFamily = FontFamily.Default

val PixelLabelStyle = TextStyle(
    fontFamily = PressStartFamily,
    fontSize = 9.sp,
    letterSpacing = 0.5.sp
)

val PixelNumberStyle = TextStyle(
    fontFamily = PressStartFamily,
    fontWeight = FontWeight.Black,
    fontSize = 16.sp,
    letterSpacing = (-0.5).sp
)

private val ZeltonTypography = Typography(
    displayLarge = TextStyle(fontFamily = SilkscreenFamily, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp),
    displayMedium = TextStyle(fontFamily = SilkscreenFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp),
    displaySmall = TextStyle(fontFamily = SilkscreenFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    headlineLarge = TextStyle(fontFamily = SilkscreenFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp),
    headlineMedium = TextStyle(fontFamily = SilkscreenFamily, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 27.sp),
    headlineSmall = TextStyle(fontFamily = SilkscreenFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 23.sp),
    titleLarge = TextStyle(fontFamily = SilkscreenFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp),
    titleMedium = TextStyle(fontFamily = SilkscreenFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 19.sp),
    titleSmall = TextStyle(fontFamily = SilkscreenFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 17.sp),
    bodyLarge = TextStyle(fontFamily = BodyFamily, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = BodyFamily, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = BodyFamily, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = SilkscreenFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 0.3.sp),
    labelMedium = TextStyle(fontFamily = SilkscreenFamily, fontWeight = FontWeight.Normal, fontSize = 10.sp, letterSpacing = 0.4.sp),
    labelSmall = TextStyle(fontFamily = SilkscreenFamily, fontWeight = FontWeight.Normal, fontSize = 9.sp, letterSpacing = 0.5.sp)
)

private val ZeltonShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)
)

/* ------------------------------------------------------------------ *
 *  Schemes
 * ------------------------------------------------------------------ */

private val DarkScheme = darkColorScheme(
    primary = HoneyYellow,
    onPrimary = DeepEspresso,
    primaryContainer = Color(0xFF5A3A1E),
    onPrimaryContainer = Color(0xFFFFE1A6),
    secondary = WarmGold,
    onSecondary = DeepEspresso,
    secondaryContainer = Color(0xFF4A3220),
    onSecondaryContainer = Color(0xFFF6DFB4),
    tertiary = MutedBeige,
    onTertiary = DeepEspresso,
    tertiaryContainer = Color(0xFF3C2A1A),
    onTertiaryContainer = Color(0xFFF2E3C8),
    background = Color(0xFF1C110B),
    onBackground = Color(0xFFF7E8CB),
    surface = Color(0xFF251710),
    onSurface = Color(0xFFF7E8CB),
    surfaceVariant = Color(0xFF3A2517),
    onSurfaceVariant = Color(0xFFD6BA8E),
    surfaceContainerLowest = Color(0xFF160D08),
    surfaceContainerLow = Color(0xFF21130C),
    surfaceContainer = Color(0xFF2B1B12),
    surfaceContainerHigh = Color(0xFF352114),
    surfaceContainerHighest = Color(0xFF40291A),
    outline = Color(0xFF8A6642),
    outlineVariant = Color(0xFF4E3423),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = Cream,
    inverseOnSurface = DarkChocolate,
    inversePrimary = ToastedBrown,
    scrim = Color.Black
)

private val LightScheme = lightColorScheme(
    primary = ToastedBrown,
    onPrimary = Cream,
    primaryContainer = Color(0xFFFFE6AE),
    onPrimaryContainer = DarkChocolate,
    secondary = Caramel,
    onSecondary = Cream,
    secondaryContainer = SoftVanilla,
    onSecondaryContainer = DarkChocolate,
    tertiary = WarmGold,
    onTertiary = DeepEspresso,
    tertiaryContainer = Color(0xFFFFEFC9),
    onTertiaryContainer = DarkChocolate,
    background = Color(0xFFFFF9EC),
    onBackground = Color(0xFF2B1B10),
    surface = Color(0xFFFFFDF7),
    onSurface = Color(0xFF2B1B10),
    surfaceVariant = Color(0xFFF5E6C9),
    onSurfaceVariant = Color(0xFF6F543A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFAF0),
    surfaceContainer = Color(0xFFFFF6E3),
    surfaceContainerHigh = Color(0xFFF9E9C7),
    surfaceContainerHighest = Color(0xFFEFDDBB),
    outline = Color(0xFFC9A876),
    outlineVariant = Color(0xFFE8D6B4),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFF5DF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    inverseSurface = DarkChocolate,
    inverseOnSurface = Cream,
    inversePrimary = HoneyYellow,
    scrim = Color.Black
)

@Composable
fun ZeltonTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val scheme = if (dark) DarkScheme else LightScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    MaterialTheme(colorScheme = scheme, typography = ZeltonTypography, shapes = ZeltonShapes, content = content)
}
