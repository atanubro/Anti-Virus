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
    val isDark: Boolean,
    val protectedGreen: Color,
    val protectedContainer: Color,
    val warningAmber: Color,
    val warningContainer: Color,
    val threatRed: Color,
    val threatContainer: Color,
    val cyanAccent: Color,
    val brandTitle: Color,
    val accentGold: Color,
    val accentGoldText: Color,
    val goldBright: Color,
    val goldDeep: Color,
    val goldInk: Color,
    val radarDiscFill: Color,
    val radarCenterText: Color,
    val cardBorder: Color,
    val glassSurface: Color,
    val circuitLine: Color
)

private val DarkExtendedColors = SentinelExtendedColors(
    isDark = true,
    protectedGreen = EmeraldProtected,
    protectedContainer = EmeraldSurfaceDark,
    warningAmber = AmberWarning,
    warningContainer = AmberSurfaceDark,
    threatRed = CrimsonThreat,
    threatContainer = CrimsonSurfaceDark,
    cyanAccent = GoldPrimary,
    brandTitle = GoldGlowLight,
    accentGold = GoldPrimary,
    accentGoldText = GoldGlowLight,
    goldBright = GoldGlowLight,
    goldDeep = GoldDeep,
    goldInk = GoldInkDark,
    radarDiscFill = Color(0xFF0E1015),
    radarCenterText = Color(0xFFFFF4D2),
    cardBorder = GoldBorderSubtle,
    glassSurface = Color(0xE6141821),
    circuitLine = Color(0x33D4AF37)
)

private val LightExtendedColors = SentinelExtendedColors(
    isDark = false,
    protectedGreen = Color(0xFF15803D),
    protectedContainer = Color(0xFFDCFCE7),
    warningAmber = Color(0xFFB45309),
    warningContainer = Color(0xFFFEF3C7),
    threatRed = Color(0xFFDC2626),
    threatContainer = Color(0xFFFEE2E2),
    cyanAccent = LightBluePrimary,
    brandTitle = Color(0xFF6B4704),
    accentGold = Color(0xFF9A6B12),
    accentGoldText = Color(0xFF5C3B03),
    goldBright = GoldPrimary,
    goldDeep = Color(0xFF7A530B),
    goldInk = Color(0xFF1F1604),
    radarDiscFill = Color(0xFFFDF8EC),
    radarCenterText = Color(0xFF211705),
    cardBorder = Color(0xFFD9CBA8),
    glassSurface = Color(0xF5FFFFFF),
    circuitLine = Color(0x2EB8860B)
)

val LocalSentinelColors = staticCompositionLocalOf { DarkExtendedColors }

private val SentinelDarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = GoldInkDark,
    primaryContainer = GoldContainerDark,
    onPrimaryContainer = GoldGlowLight,
    secondary = GoldWarm,
    onSecondary = GoldInkDark,
    secondaryContainer = CharcoalElevated,
    onSecondaryContainer = Color(0xFFF5E6C0),
    tertiary = EmeraldProtected,
    onTertiary = Color(0xFF022C22),
    background = ObsidianBlack,
    onBackground = Color(0xFFF8F4EA),
    surface = CarbonSurface,
    onSurface = Color(0xFFF8F4EA),
    surfaceVariant = CharcoalCard,
    onSurfaceVariant = Color(0xFFA8A090),
    outline = GoldBorderSubtle,
    outlineVariant = Color(0xFF292418),
    error = CrimsonThreat,
    onError = Color.White,
    errorContainer = CrimsonSurfaceDark,
    onErrorContainer = Color(0xFFFECACA)
)

private val SentinelLightColorScheme = lightColorScheme(
    primary = LightBluePrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFAF0D7),
    onPrimaryContainer = Color(0xFF3B2804),
    secondary = LightCyanSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF5E8C8),
    onSecondaryContainer = Color(0xFF422E06),
    tertiary = Color(0xFF15803D),
    onTertiary = Color.White,
    background = LightIceBackground,
    onBackground = LightInkPrimary,
    surface = LightCardSurface,
    onSurface = LightInkPrimary,
    surfaceVariant = LightCardVariant,
    onSurfaceVariant = LightInkSecondary,
    outline = Color(0xFFD6C7A3),
    outlineVariant = Color(0xFFEAE2CE),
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
fun resolveDarkTheme(themeMode: ThemeMode): Boolean {
    return when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
}

@Composable
fun SentinelGuardTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = resolveDarkTheme(themeMode)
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
