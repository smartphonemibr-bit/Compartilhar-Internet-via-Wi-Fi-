package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = CyanPulse,
    onPrimary = Color(0xFF00201C),
    primaryContainer = CyanDeep,
    onPrimaryContainer = Color(0xFF7CF8E8),
    secondary = EmeraldSignal,
    onSecondary = Color(0xFF00210B),
    secondaryContainer = EmeraldDeep,
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = AmberNotice,
    onTertiary = Color(0xFF2B1700),
    tertiaryContainer = AmberDeep,
    onTertiaryContainer = Color(0xFFFDE68A),
    error = RoseAlert,
    onError = Color(0xFF4C0519),
    errorContainer = RoseDeep,
    onErrorContainer = Color(0xFFFFD9E2),
    background = ObsidianBg,
    onBackground = InkLight,
    surface = ObsidianSurface,
    onSurface = InkLight,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF1F2B38),
)

private val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealContainer,
    onPrimaryContainer = TealOnContainer,
    secondary = SkySecondary,
    onSecondary = Color.White,
    secondaryContainer = SkyContainer,
    onSecondaryContainer = SkyOnContainer,
    tertiary = AmberNotice,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = MistBg,
    onBackground = InkDark,
    surface = MistSurface,
    onSurface = InkDark,
    surfaceVariant = MistSurfaceVariant,
    onSurfaceVariant = InkDarkMuted,
    surfaceContainerLowest = MistSurface,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = MistSurfaceVariant,
    surfaceContainerHigh = Color(0xFFDDE5EE),
    outline = MistOutline,
    outlineVariant = Color(0xFFE2E8F0),
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun RoteadorWifiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
