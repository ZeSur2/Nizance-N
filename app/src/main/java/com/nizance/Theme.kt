package com.nizance

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val Serif = FontFamily.Serif

/** Per-note tints. Index 0 = none. */
val NoteTints = listOf(
    Color.Transparent, Color(0xFFD97757), Color(0xFF8FAE8B),
    Color(0xFF7BA7C9), Color(0xFFB08BC9), Color(0xFFD9B26F)
)

class Preset(val name: String, val bg: Color, val surface: Color, val dark: Boolean, val glow: Color)

val Presets = listOf(
    Preset("Charcoal", Color(0xFF262624), Color(0xFF30302E), true, Color(0xFFD97757)),
    Preset("Midnight", Color(0xFF0F1115), Color(0xFF1A1D23), true, Color(0xFF5B7FBF)),
    Preset("Forest", Color(0xFF1B2320), Color(0xFF25302B), true, Color(0xFF6FAE8B)),
    Preset("Plum", Color(0xFF241E29), Color(0xFF30283A), true, Color(0xFFB08BC9)),
    Preset("AMOLED", Color(0xFF000000), Color(0xFF131313), true, Color(0xFF777777)),
    Preset("Cream", Color(0xFFFAF9F5), Color(0xFFF0EEE6), false, Color(0xFFD97757))
)

/** Mono (white / ink) is the default accent. */
val Accents = listOf(
    "Mono" to Color.Unspecified, "Terracotta" to Color(0xFFD97757), "Sage" to Color(0xFF8FAE8B),
    "Sky" to Color(0xFF7BA7C9), "Plum" to Color(0xFFB08BC9), "Sand" to Color(0xFFD9B26F)
)

class Look(
    val glass: Float, val radius: Dp, val font: FontFamily,
    val folderCols: Int = 2, val tileScale: Float = 1f, val iconScale: Float = 1f
)

val LocalLook = compositionLocalOf { Look(.8f, 20.dp, FontFamily.Serif) }

@Composable
fun titleFont(): FontFamily = LocalLook.current.font

@Composable
fun NizanceTheme(vm: VM, content: @Composable () -> Unit) {
    val p = Presets[vm.themeIdx.coerceIn(0, Presets.lastIndex)]
    val onBg = if (p.dark) Color(0xFFF0EEE6) else Color(0xFF1F1E1D)
    val muted = if (p.dark) Color(0xFFA9A69C) else Color(0xFF6B6963)
    val outline = if (p.dark) Color(0xFF6B6963) else Color(0xFF9A978D)
    val a = Accents[vm.accentIdx.coerceIn(0, Accents.lastIndex)].second
    val primary = if (a == Color.Unspecified) onBg else a
    val onPrimary = if (primary.luminance() > .5f) Color(0xFF1F1E1D) else Color.White
    val sv = lerp(p.surface, onBg, .08f)
    val scheme = if (p.dark) darkColorScheme(
        primary = primary, onPrimary = onPrimary, background = p.bg, onBackground = onBg,
        surface = p.surface, onSurface = onBg, surfaceVariant = sv, onSurfaceVariant = muted, outline = outline,
        surfaceContainer = p.surface, surfaceContainerLow = p.surface, surfaceContainerHigh = sv, surfaceContainerHighest = sv
    ) else lightColorScheme(
        primary = primary, onPrimary = onPrimary, background = p.bg, onBackground = onBg,
        surface = p.surface, onSurface = onBg, surfaceVariant = sv, onSurfaceVariant = muted, outline = outline,
        surfaceContainer = p.surface, surfaceContainerLow = p.surface, surfaceContainerHigh = sv, surfaceContainerHighest = sv
    )
    val look = Look(
        vm.glass, listOf(8.dp, 20.dp, 30.dp)[vm.corner.coerceIn(0, 2)],
        if (vm.serifTitles) FontFamily.Serif else FontFamily.Default,
        vm.folderCols, vm.tileScale, vm.iconScale
    )
    val view = LocalView.current
    SideEffect {
        val w = (view.context as? Activity)?.window
        if (w != null) {
            val c = WindowCompat.getInsetsController(w, view)
            c.isAppearanceLightStatusBars = !p.dark
            c.isAppearanceLightNavigationBars = !p.dark
        }
    }
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalLook provides look, content = content)
    }
}
