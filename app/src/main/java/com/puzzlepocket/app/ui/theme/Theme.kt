package com.puzzlepocket.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.puzzlepocket.core.shop.ThemeCatalog
import com.puzzlepocket.core.shop.ThemeSpec

/** The 7 game colours of the current theme (pieces, balls, card symbols). */
val LocalTileColors = staticCompositionLocalOf { ThemeCatalog.byId(ThemeCatalog.DEFAULT_ID).tiles.map { Color(it) } }

fun ThemeSpec.isLight(): Boolean = Color(background).luminance() > 0.5f

@Composable
fun PuzzlePocketTheme(spec: ThemeSpec, content: @Composable () -> Unit) {
    val scheme = remember(spec.id) {
        val bg = Color(spec.background)
        val text = Color(spec.text)
        val onPrimary = if (Color(spec.primary).luminance() > 0.5f) Color(0xFF101010) else Color.White
        val onAccent = if (Color(spec.accent).luminance() > 0.5f) Color(0xFF101010) else Color.White
        if (spec.isLight()) {
            lightColorScheme(
                primary = Color(spec.primary), onPrimary = onPrimary,
                secondary = Color(spec.accent), onSecondary = onAccent,
                background = bg, onBackground = text,
                surface = Color(spec.card), onSurface = text,
                surfaceVariant = Color(spec.cardHigh), onSurfaceVariant = text.copy(alpha = 0.7f),
                error = Color(0xFFD32F2F),
            )
        } else {
            darkColorScheme(
                primary = Color(spec.primary), onPrimary = onPrimary,
                secondary = Color(spec.accent), onSecondary = onAccent,
                background = bg, onBackground = text,
                surface = Color(spec.card), onSurface = text,
                surfaceVariant = Color(spec.cardHigh), onSurfaceVariant = text.copy(alpha = 0.75f),
                error = Color(0xFFFF6E6E),
            )
        }
    }
    val tiles = remember(spec.id) { spec.tiles.map { Color(it) } }
    CompositionLocalProvider(LocalTileColors provides tiles) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
