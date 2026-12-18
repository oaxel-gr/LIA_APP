package mx.lia.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mx.lia.app.ui.theme.Lia

data class NavItem(val route: String, val label: String, val icon: ImageVector)

/**
 * Un solo menú flotante de cristal. El destino activo se expande y muestra su nombre
 * (lente de cristal con el color de acento); los demás son solo icono de 48dp.
 */
@Composable
fun GlassNavBar(items: List<NavItem>, current: String?, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = Lia.colors
    val shape = RoundedCornerShape(33.dp)
    Row(
        modifier
            .navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)
            .fillMaxWidth().height(66.dp)
            .shadow(22.dp, shape, ambientColor = Color.Black.copy(alpha = 0.4f), spotColor = Color.Black.copy(alpha = 0.4f))
            .glass(shape, high = true)
            .padding(9.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            val active = item.route == current
            val tint by animateColorAsState(if (active) c.accentSoft else c.mute, label = "tint")
            val lens = if (active) Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.04f))) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
            Row(
                Modifier
                    .height(48.dp)
                    .background(if (active) c.accent.copy(alpha = 0.20f) else Color.Transparent, RoundedCornerShape(24.dp))
                    .background(lens, RoundedCornerShape(24.dp))
                    .clickable(remember { MutableInteractionSource() }, null) { onSelect(item.route) }
                    .padding(horizontal = 13.dp)
                    .semantics { role = Role.Tab; contentDescription = item.label },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(item.icon, null, tint = tint, modifier = Modifier.width(22.dp).height(22.dp))
                AnimatedVisibility(active, enter = expandHorizontally() + fadeIn(), exit = shrinkHorizontally() + fadeOut()) {
                    Row { Spacer(Modifier.width(7.dp)); Text(item.label, color = tint, fontSize = 13.5.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
