package mx.lia.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mx.lia.app.ui.theme.Lia

/** Anillo "Halo": firma de Lía. Sirve de estado de conexión, voz y radar. Respeta reducir movimiento si [animated] = false. */
@Composable
fun Halo(size: Dp = 120.dp, animated: Boolean = true, stroke: Dp = 6.dp, modifier: Modifier = Modifier) {
    val c = Lia.colors
    val t = rememberInfiniteTransition(label = "halo")
    val angle by t.animateFloat(0f, 360f, infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart), label = "angle")
    Canvas(modifier.size(size).rotate(if (animated) angle else 0f)) {
        val w = stroke.toPx()
        drawCircle(
            brush = Brush.sweepGradient(listOf(c.accent, c.galaxy, c.accent.copy(alpha = 0.15f), c.accent), center = Offset(this.size.width / 2, this.size.height / 2)),
            radius = (this.size.minDimension - w) / 2, style = Stroke(w, cap = StrokeCap.Round),
        )
    }
}
