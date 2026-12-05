package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.preferences.ThemeMode

@Immutable
data class SentinelExtendedColors(
    val protectedGreen: Color,
    val protectedContainer: Color,
    val warningAmber: Color,
    val warningContainer: Color,
    val threatRed: Color,
    val threatContainer: Color,
    val cyanAccent: Color,
    val cardBorder: Color,
    val glassSurface: Color
)

private val DarkExtendedColors = SentinelExtendedColors(
    protectedGreen = EmeraldProtected,
    protectedContainer = Color(0xFF0B352A),
    warningAmber = AmberWarning,
    warningContainer = Color(0xFF3E2406),
    threatRed = CrimsonThreat,
    threatContainer = Color(0xFF441016),
    cyanAccent = ElectricCyan,
    cardBorder = CyberBorder,
    glassSurface = Color(0xCC152238)
)

private val LightExtendedColors = SentinelExtendedColors(
    protectedGreen = Color(0xFF059669),
    protectedContainer = Color(0xFFD1FAE5),
    warningAmber = Color(0xFFD97706),
    warningContainer = Color(0xFFFEF3C7),
    threatRed = Color(0xFFDC2626),
    threatContainer = Color(0xFFFEE2E2),
    cyanAccent = LightCyanSecondary,
    cardBorder = Color(0xFFCBD5E1),
    glassSurface = Color(0xF0FFFFFF)
)

val LocalSentinelColors = staticCompositionLocalOf { DarkExtendedColors }

private val SentinelDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF001F29),
    primaryContainer = Color(0xFF0C3559),
    onPrimaryContainer = IceBlueTint,
    secondary = CyberBlue,
    onSecondary = Color.White,
    secondaryContainer = ElevatedGraphite,
    onSecondaryContainer = Color(0xFFDCEBFF),
    tertiary = EmeraldProtected,
    onTertiary = Color(0xFF022C22),
    background = DeepAbyssNavy,
    onBackground = Color(0xFFF1F5F9),
    surface = MidnightSlate,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = GlassGraphite,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = CyberBorder,
    outlineVariant = Color(0xFF1E2D45),
    error = CrimsonThreat,
    onError = Color.White,
    errorContainer = CrimsonSurfaceDark,
    onErrorContainer = Color(0xFFFECACA)
)

private val SentinelLightColorScheme = lightColorScheme(
    primary = LightBluePrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF0B2948),
    secondary = LightCyanSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    background = LightIceBackground,
    onBackground = LightInkPrimary,
    surface = LightCardSurface,
    onSurface = LightInkPrimary,
    surfaceVariant = LightCardVariant,
    onSurfaceVariant = LightInkSecondary,
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

val SentinelShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SentinelGuardTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) SentinelDarkColorScheme else SentinelLightColorScheme
    val extended = if (isDark) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalSentinelColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SentinelTypography,
            shapes = SentinelShapes,
            content = content
        )
    }
}
