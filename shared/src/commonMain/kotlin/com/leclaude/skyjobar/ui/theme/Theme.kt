package com.leclaude.skyjobar.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF5B2A6E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF0DFF6),
    onPrimaryContainer = Color(0xFF2A0C36),
    secondary = Color(0xFF8A5000),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE6C7),
    onSecondaryContainer = Color(0xFF2D1700),
    background = Color(0xFFF8F5F8),
    onBackground = Color(0xFF1F1B20),
    surface = Color(0xFFF8F5F8),
    onSurface = Color(0xFF1F1B20),
    surfaceVariant = Color(0xFFE8E0E8),
    onSurfaceVariant = Color(0xFF514A53),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFEFE8EF),
    outlineVariant = Color(0xFFD2C8D3),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE2B5F2),
    onPrimary = Color(0xFF42135A),
    primaryContainer = Color(0xFF5B2A6E),
    onPrimaryContainer = Color(0xFFF0DFF6),
    secondary = Color(0xFFFFB95F),
    onSecondary = Color(0xFF4A2800),
    secondaryContainer = Color(0xFF693C00),
    onSecondaryContainer = Color(0xFFFFDDB6),
    background = Color(0xFF161217),
    onBackground = Color(0xFFE9E0E8),
    surface = Color(0xFF161217),
    onSurface = Color(0xFFE9E0E8),
    surfaceVariant = Color(0xFF4B444D),
    onSurfaceVariant = Color(0xFFCEC3CF),
    surfaceContainerLow = Color(0xFF1E1A1F),
    surfaceContainer = Color(0xFF231E24),
    surfaceContainerHigh = Color(0xFF2D282E),
    surfaceContainerHighest = Color(0xFF383339),
    outlineVariant = Color(0xFF4B444D),
)

/** Thème de l'application : palette propre (prune et ambre) sur Android et sur le web, clair ou sombre. */
@Composable
fun SkyjobarTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = skyjobarTypography(),
        content = content,
    )
}
