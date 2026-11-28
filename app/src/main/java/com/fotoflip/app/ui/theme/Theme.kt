package com.fotoflip.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = FlipPurple,
    onPrimary = Color.White,
    primaryContainer = FlipPurpleDeep,
    onPrimaryContainer = Color.White,
    secondary = KeepGreen,
    onSecondary = Color(0xFF06231A),
    tertiary = DiscardRed,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkOnSurfaceMuted,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceHigh,
    error = DiscardRed,
    onError = Color.White,
    outline = Color(0xFF4A4959),
)

private val LightColors = lightColorScheme(
    primary = FlipPurpleDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4DCFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFF0E8F69),
    onSecondary = Color.White,
    tertiary = Color(0xFFD63C41),
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightOnSurfaceMuted,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceHigh,
    error = Color(0xFFD63C41),
    onError = Color.White,
    outline = Color(0xFFB5B2C4),
)

@Composable
fun FotoFlipTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
