package com.example.darkfileexplorer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AppBg = Color(0xFF0F1115)
val CardBg = Color(0xFF181B20)
val CardSelected = Color(0xFF242933)
val Accent = Color(0xFF8AB4F8)
val TextPrimary = Color(0xFFE6E8EC)
val TextSecondary = Color(0xFF9AA0A6)
val ColorDanger = Color(0xFFF28B82)
val ColorGreen = Color(0xFF34A853)
val ColorRed = Color(0xFFEA4335)
val ColorYellow = Color(0xFFFBBC04)
val ColorCyan = Color(0xFF4ECDC4)
val ColorPurple = Color(0xFF9C8CFF)
val TrackColor = Color(0xFF2A2F38)

private val DarkColors = darkColorScheme(
    primary = Accent,
    onPrimary = AppBg,
    background = AppBg,
    onBackground = TextPrimary,
    surface = CardBg,
    onSurface = TextPrimary,
    surfaceVariant = CardSelected,
    onSurfaceVariant = TextSecondary,
    secondary = Accent,
    error = ColorDanger
)

@Composable
fun DarkFileExplorerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, content = content)
}
