package mx.lia.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mx.lia.app.ui.theme.Lia

/** Botón principal: perla 3D (oscuro) o azul profundo 3D (claro) con destello de acento. */
@Composable
fun PearlButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = Lia.colors
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .fillMaxWidth().height(58.dp)
            .shadow(18.dp, shape, ambientColor = c.accent.copy(alpha = 0.5f), spotColor = c.accent.copy(alpha = 0.5f))
            .background(c.pearlEdge, shape)                       // canto inferior
            .padding(bottom = 3.dp)
            .background(Brush.verticalGradient(listOf(c.pearlTop, c.pearlBottom)), shape)
            .background(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.38f), 0.5f to Color.White.copy(alpha = 0.04f), 0.52f to Color.Transparent), shape) // brillo
            .border(1.dp, Color.White.copy(alpha = 0.55f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = c.onPearl, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
}

/** Botón secundario de cristal. */
@Composable
fun GlassButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = Lia.colors
    Box(modifier.fillMaxWidth().height(52.dp).glass(RoundedCornerShape(20.dp)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(text, color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}
