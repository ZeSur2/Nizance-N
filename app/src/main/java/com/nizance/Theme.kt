package com.nizance

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

val Accent = Color(0xFFD97757)
val Serif = FontFamily.Serif

/** Per-note tints. Index 0 = none. */
val NoteTints = listOf(
    Color.Transparent, Color(0xFFD97757), Color(0xFF8FAE8B),
    Color(0xFF7BA7C9), Color(0xFFB08BC9), Color(0xFFD9B26F)
)

// Claude-style warm charcoal (dark) and warm cream (light)
private val DarkScheme = darkColorScheme(
    primary = Color(0xFFD97757), onPrimary = Color(0xFF1F1E1D),
    background = Color(0xFF262624), onBackground = Color(0xFFF0EEE6),
    surface = Color(0xFF30302E), onSurface = Color(0xFFF0EEE6),
    surfaceVariant = Color(0xFF3A3936), onSurfaceVariant = Color(0xFFA9A69C),
    outline = Color(0xFF6B6963),
    surfaceContainer = Color(0xFF30302E), surfaceContainerLow = Color(0xFF30302E),
    surfaceContainerHigh = Color(0xFF353432), surfaceContainerHighest = Color(0xFF3A3936)
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFFC96442), onPrimary = Color.White,
    background = Color(0xFFFAF9F5), onBackground = Color(0xFF1F1E1D),
    surface = Color(0xFFF0EEE6), onSurface = Color(0xFF1F1E1D),
    surfaceVariant = Color(0xFFE8E5DB), onSurfaceVariant = Color(0xFF6B6963),
    outline = Color(0xFF9A978D),
    surfaceContainer = Color(0xFFF0EEE6), surfaceContainerLow = Color(0xFFF0EEE6),
    surfaceContainerHigh = Color(0xFFEBE8DE), surfaceContainerHighest = Color(0xFFE8E5DB)
)

@Composable
fun NizanceTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkScheme else LightScheme, content = content)
}
