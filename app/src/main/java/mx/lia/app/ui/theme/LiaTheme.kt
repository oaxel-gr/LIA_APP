package mx.lia.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import mx.lia.app.data.Accent
import mx.lia.app.data.AppearanceState
import mx.lia.app.data.Galaxy
import mx.lia.app.data.ThemeMode

/** Tokens del diseño v5 "Obsidiana" (oscuro) y del tema claro. */
data class LiaColors(
    val isDark: Boolean,
    val bgBrush: Brush,
    val glow: Color,
    val ink: Color,
    val mute: Color,
    val line: Color,
    val glass: Color,       // relleno del cristal (blanco translúcido)
    val glassHigh: Color,   // cristal del menú
    val accent: Color,
    val accentSoft: Color,  // texto de acento
    val accentDeep: Color,
    val onAccent: Color,
    val galaxy: Color,
    val ok: Color,
    val danger: Color,
    val warn: Color,
    val pearlTop: Color,
    val pearlBottom: Color,
    val pearlEdge: Color,
    val onPearl: Color,
)

private data class AccentSet(val main: Color, val soft: Color, val deep: Color)

private fun accentSet(a: Accent) = when (a) {
    Accent.VIOLET -> AccentSet(Color(0xFFA78BFA), Color(0xFFCDBDFF), Color(0xFF8D6DF2))
    Accent.EMERALD -> AccentSet(Color(0xFF34E3A4), Color(0xFF7BF6C6), Color(0xFF12B77D))
    Accent.AQUA -> AccentSet(Color(0xFF22C7D6), Color(0xFF6FE3EE), Color(0xFF0E8FA0))
    Accent.BLUE -> AccentSet(Color(0xFF3A6FE0), Color(0xFF7FA3F5), Color(0xFF1B3F94))
    Accent.AMBER -> AccentSet(Color(0xFFFFB84D), Color(0xFFFFD58F), Color(0xFFE08A12))
    Accent.CORAL -> AccentSet(Color(0xFFFF7A70), Color(0xFFFFAAA3), Color(0xFFD9483D))
}

private fun galaxyColor(g: Galaxy) = when (g) {
    Galaxy.LILAC -> Color(0xFFB49CFF)
    Galaxy.BLUE -> Color(0xFF7FA3F5)
    Galaxy.ROSE -> Color(0xFFFF9BC0)
    Galaxy.NONE -> Color(0xFF9B9BAA)
}

fun liaColors(s: AppearanceState, systemDark: Boolean): LiaColors {
    val dark = when (s.mode) { ThemeMode.DARK -> true; ThemeMode.LIGHT -> false; ThemeMode.SYSTEM -> systemDark }
    val a = accentSet(s.accent)
    val gal = galaxyColor(s.galaxy)
    return if (dark) LiaColors(
        isDark = true,
        bgBrush = Brush.verticalGradient(listOf(Color(0xFF14141A), Color(0xFF0C0C10), Color(0xFF0E0D15))),
        glow = gal.copy(alpha = 0.20f),
        ink = Color(0xFFF2F2F6), mute = Color(0xFF9B9BAA), line = Color.White.copy(alpha = 0.10f),
        glass = Color.White.copy(alpha = s.glass.alpha), glassHigh = Color.White.copy(alpha = s.glass.alpha + 0.035f),
        accent = a.main, accentSoft = a.soft, accentDeep = a.deep, onAccent = Color(0xFF0F0A22), galaxy = gal,
        ok = Color(0xFF86E0C4), danger = Color(0xFFFF8F88), warn = Color(0xFFFFCB6E),
        pearlTop = Color(0xFFFFFFFF), pearlBottom = Color(0xFFCBCBD8), pearlEdge = Color(0xFF7C7C8E), onPearl = Color(0xFF0F0A22),
    ) else LiaColors(
        isDark = false,
        bgBrush = Brush.verticalGradient(listOf(Color(0xFFF5FAFD), Color(0xFFE8F2F7), Color(0xFFEAF5F2))),
        glow = Color(0xFF3CC8B8).copy(alpha = 0.24f),
        ink = Color(0xFF0E1D3F), mute = Color(0xFF4B5C80), line = Color.White.copy(alpha = 0.85f),
        glass = Color.White.copy(alpha = 0.55f + s.glass.alpha), glassHigh = Color.White.copy(alpha = 0.70f + s.glass.alpha),
        accent = if (s.accent == Accent.VIOLET) Color(0xFF1B3F94) else a.deep,
        accentSoft = if (s.accent == Accent.VIOLET) Color(0xFF1B3F94) else a.deep,
        accentDeep = if (s.accent == Accent.VIOLET) Color(0xFF16367F) else a.deep,
        onAccent = Color.White, galaxy = Color(0xFF22B0A3),
        ok = Color(0xFF0C6F66), danger = Color(0xFFD9483D), warn = Color(0xFFA66F00),
        pearlTop = Color(0xFF3D68C8), pearlBottom = Color(0xFF16367F), pearlEdge = Color(0xFF0B2260), onPearl = Color.White,
    )
}

val LocalLia = staticCompositionLocalOf<LiaColors> { error("LiaTheme no está en la jerarquía") }
val LocalAppearance = staticCompositionLocalOf { AppearanceState() }

@Composable
fun LiaTheme(appearance: AppearanceState, content: @Composable () -> Unit) {
    val colors = liaColors(appearance, isSystemInDarkTheme())
    val scheme = if (colors.isDark) darkColorScheme(primary = colors.accent, background = Color(0xFF0C0C10), surface = Color(0xFF14141A), onSurface = colors.ink)
    else lightColorScheme(primary = colors.accent, background = Color(0xFFE8F2F7), surface = Color.White, onSurface = colors.ink)
    CompositionLocalProvider(LocalLia provides colors, LocalAppearance provides appearance) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

object Lia { val colors: LiaColors @Composable get() = LocalLia.current }
