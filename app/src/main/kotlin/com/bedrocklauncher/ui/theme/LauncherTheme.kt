package com.bedrocklauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.bedrocklauncher.model.LauncherAccent

@Immutable
data class LauncherPalette(
    val sidebarBg: Color = Color(0xFF141414),
    val canvasBg: Color = Color(0xFF1B1B1B),
    val surface: Color = Color(0xFF242424),
    val surfaceElevated: Color = Color(0xFF2C2C2C),
    val border: Color = Color(0xFF3A3A3A),
    val borderStrong: Color = Color(0xFF4D4D4D),
    val textPrimary: Color = Color(0xFFF3F3F3),
    val textSecondary: Color = Color(0xFFB5B5B5),
    val textMuted: Color = Color(0xFF838383),
    val warning: Color = Color(0xFFE0A422),
    val danger: Color = Color(0xFFD14343),
    val info: Color = Color(0xFF4B9CD3),
    val accentBase: Color = Color(0xFF3C8527),
    val accentHighlight: Color = Color(0xFF52A535),
    val accentShadow: Color = Color(0xFF2A641C),
    val accentText: Color = Color(0xFFFFFFFF)
)

val LocalLauncherPalette = staticCompositionLocalOf { LauncherPalette() }

private fun paletteForAccent(accent: LauncherAccent): LauncherPalette {
    return when (accent) {
        LauncherAccent.EMERALD -> LauncherPalette(
            accentBase = Color(0xFF3C8527),
            accentHighlight = Color(0xFF52A535),
            accentShadow = Color(0xFF2A641C)
        )
        LauncherAccent.DIAMOND -> LauncherPalette(
            accentBase = Color(0xFF1F7A8C),
            accentHighlight = Color(0xFF2E9FB5),
            accentShadow = Color(0xFF14525E)
        )
        LauncherAccent.GOLD -> LauncherPalette(
            accentBase = Color(0xFFB07D18),
            accentHighlight = Color(0xFFD19A24),
            accentShadow = Color(0xFF7B560E)
        )
        LauncherAccent.NETHERITE -> LauncherPalette(
            accentBase = Color(0xFF5A5255),
            accentHighlight = Color(0xFF746B6E),
            accentShadow = Color(0xFF3B3537)
        )
    }
}

private val LauncherTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.6.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.3.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        letterSpacing = 0.7.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        letterSpacing = 0.8.sp
    )
)

@Composable
fun BedrockLauncherTheme(
    accent: LauncherAccent = LauncherAccent.EMERALD,
    content: @Composable () -> Unit
) {
    val palette = paletteForAccent(accent)
    val colorScheme = darkColorScheme(
        primary = palette.accentBase,
        onPrimary = palette.accentText,
        background = palette.canvasBg,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceElevated,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.border,
        error = palette.danger
    )

    CompositionLocalProvider(LocalLauncherPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LauncherTypography,
            content = content
        )
    }
}
