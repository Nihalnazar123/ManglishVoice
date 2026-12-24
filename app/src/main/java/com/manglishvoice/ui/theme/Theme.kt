package com.manglishvoice.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = TealPrimary,
    onPrimary = SurfaceCardLight,
    primaryContainer = TealLight,
    onPrimaryContainer = TealDark,
    background = SurfaceLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceCardLight,
    onSurface = OnSurfaceLight,
    onSurfaceVariant = OnSurfaceMutedLight
)

private val DarkColors = darkColorScheme(
    primary = TealSoft,
    onPrimary = SurfaceDark,
    primaryContainer = TealDark,
    onPrimaryContainer = TealLight,
    background = SurfaceDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceCardDark,
    onSurface = OnSurfaceDark,
    onSurfaceVariant = OnSurfaceMutedDark
)

@Composable
fun ManglishVoiceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content
    )
}
