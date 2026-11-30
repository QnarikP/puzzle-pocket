package com.puzzlepocket.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Night = Color(0xFF1B1F3B)
val NightCard = Color(0xFF272C52)
val NightCardHigh = Color(0xFF343A6B)
val Accent = Color(0xFFFFD54F)

private val colors = darkColorScheme(
    primary = Color(0xFF8C9EFF),
    onPrimary = Color(0xFF0A0F2E),
    secondary = Accent,
    onSecondary = Color(0xFF2A2000),
    background = Night,
    onBackground = Color(0xFFE8EAF6),
    surface = NightCard,
    onSurface = Color(0xFFE8EAF6),
    surfaceVariant = NightCardHigh,
    onSurfaceVariant = Color(0xFFC5CAE9),
    error = Color(0xFFFF6E6E),
)

@Composable
fun PuzzlePocketTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, content = content)
}
