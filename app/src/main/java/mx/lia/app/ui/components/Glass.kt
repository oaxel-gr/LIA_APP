package mx.lia.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import mx.lia.app.data.Backdrop
import mx.lia.app.ui.theme.Lia
import mx.lia.app.ui.theme.LocalAppearance

val LocalHaze = compositionLocalOf<HazeState> { error("Falta LiaBackground arriba en la jerarquía") }

/** Fondo de pantalla. Es la "fuente" que el cristal desenfoca. Ponla en la raíz de cada pantalla. */
@Composable
fun LiaBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val c = Lia.colors
    val haze = remember { HazeState() }
    val backdrop = LocalAppearance.current.backdrop
    CompositionLocalProvider(LocalHaze provides haze) {
        Box(modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().hazeSource(haze).background(c.bgBrush).drawBehind {
                // destello principal arriba a la derecha (la "galaxia")
                drawCircle(
                    Brush.radialGradient(listOf(c.glow, Color.Transparent), center = Offset(size.width * 0.9f, size.height * 0.02f), radius = size.width * 0.75f),
                    radius = size.width * 0.75f, center = Offset(size.width * 0.9f, size.height * 0.02f),
                )
                if (backdrop == Backdrop.GALAXY) drawCircle(
                    Brush.radialGradient(listOf(c.glow.copy(alpha = c.glow.alpha * 0.6f), Color.Transparent), center = Offset(size.width * 0.05f, size.height * 0.75f), radius = size.width * 0.6f),
                    radius = size.width * 0.6f, center = Offset(size.width * 0.05f, size.height * 0.75f),
                )
            })
            content()
        }
    }
}

/** Cristal líquido: desenfoque real del fondo, tinte, borde con luz arriba y sombra suave. */
@Composable
fun Modifier.glass(shape: Shape = RoundedCornerShape(26.dp), high: Boolean = false): Modifier {
    val c = Lia.colors
    val level = LocalAppearance.current.glass
    val tint = if (high) c.glassHigh else c.glass
    return this
        .clip(shape)
        .hazeEffect(LocalHaze.current, HazeStyle(blurRadius = level.blur.dp, tint = HazeTint(tint)))
        .background(tint.copy(alpha = tint.alpha * 0.5f), shape)
        .border(
            BorderStroke(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = if (c.isDark) 0.22f else 0.95f), c.line, c.line.copy(alpha = c.line.alpha * 0.6f)))),
            shape,
        )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val base = modifier.shadow(14.dp, shape, ambientColor = Color.Black.copy(alpha = 0.25f), spotColor = Color.Black.copy(alpha = 0.25f)).glass(shape)
    val m = if (onClick != null) base.clickable(remember { MutableInteractionSource() }, null, onClick = onClick) else base
    Box(m, content = content)
}

@Composable
fun CircleGlass(size: Dp = 44.dp, onClick: () -> Unit = {}, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.size(size).glass(CircleShape).clickable(onClick = onClick), contentAlignment = androidx.compose.ui.Alignment.Center, content = content)
}
