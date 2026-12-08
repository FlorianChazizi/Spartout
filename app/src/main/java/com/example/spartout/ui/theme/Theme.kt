package com.example.spartout.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class ThemeMode { SYSTEM, LIGHT, DARK }

private val DarkColorScheme = darkColorScheme(
    primary = SpartoutRed,
    onPrimary = Color.White,
    primaryContainer = SpartoutRedDark,
    onPrimaryContainer = Color.White,
    secondary = SpartoutRedLight,
    background = SpartoutBlack,
    onBackground = Color(0xFFF2F2F2),
    surface = SpartoutBlack,
    onSurface = Color(0xFFF2F2F2),
    surfaceVariant = Color(0xFF242424),
    onSurfaceVariant = Color(0xFFB4B2A9),
    surfaceContainer = Color(0xFF1E1E1E),
    surfaceContainerHigh = Color(0xFF262626),
    surfaceContainerHighest = Color(0xFF2E2E2E),
    outline = Color(0xFF444441),
    outlineVariant = Color(0xFF333333),
)

private val LightColorScheme = lightColorScheme(
    primary = SpartoutRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFCEBEB),
    onPrimaryContainer = SpartoutRedDark,
    secondary = SpartoutRedDark,
    background = Color(0xFFFAFAF8),
    onBackground = Color(0xFF1A1A1A),
    surface = Color(0xFFFAFAF8),
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFF1EFE8),
    onSurfaceVariant = Color(0xFF5F5E5A),
    surfaceContainer = Color(0xFFF1EFE8),
    surfaceContainerHigh = Color(0xFFEAE8E1),
    surfaceContainerHighest = Color(0xFFE2E0D8),
    outline = Color(0xFFB4B2A9),
    outlineVariant = Color(0xFFD3D1C7),
)

@Composable
fun SpartoutTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
