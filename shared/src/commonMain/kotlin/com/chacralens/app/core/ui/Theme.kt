package com.chacralens.app.core.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Brand palette used across the app (mockup: field green + harvest amber on a warm ground). */
object ChacraColors {
    val Green = Color(0xFF1F5135)
    val GreenContainer = Color(0xFFE4ECE4)
    val Ground = Color(0xFFF7F6F1)
    val Surface = Color(0xFFFFFFFF)
    val Ink = Color(0xFF1C1F1A)
    val InkMuted = Color(0xFF4E554B)
    val Outline = Color(0xFFD9D7CE)
    val AlertContainer = Color(0xFFFFF4E5)
    val AlertInk = Color(0xFF5C2E00)
    val Error = Color(0xFFB91C1C)
}

private val LightColors = lightColorScheme(
    primary = ChacraColors.Green,
    onPrimary = Color.White,
    primaryContainer = ChacraColors.GreenContainer,
    onPrimaryContainer = ChacraColors.Green,
    background = ChacraColors.Ground,
    onBackground = ChacraColors.Ink,
    surface = ChacraColors.Surface,
    onSurface = ChacraColors.Ink,
    surfaceVariant = ChacraColors.Ground,
    onSurfaceVariant = ChacraColors.InkMuted,
    outline = ChacraColors.Outline,
    error = ChacraColors.Error,
)

/** App theme (Material 3). */
@Composable
fun ChacraTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, content = content)
}
