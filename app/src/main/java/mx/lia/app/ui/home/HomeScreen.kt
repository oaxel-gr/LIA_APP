package mx.lia.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mx.lia.app.ui.components.GlassCard
import mx.lia.app.ui.components.Halo
import mx.lia.app.ui.components.LiaBackground
import mx.lia.app.ui.theme.Lia

/** Fase 1: datos de ejemplo. En la fase 3 el destino y el tiempo vienen de la ruta real. */
@Composable
fun HomeScreen(userName: String = "Axel", onOpenMap: () -> Unit, onOpenProfile: () -> Unit) {
    val c = Lia.colors
    LiaBackground {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Hola, $userName", color = c.mute, fontSize = 15.sp)
                    Text("¿A dónde vamos hoy?", color = c.ink, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                }
                GlassCard(Modifier.size(46.dp), shape = CircleShape, onClick = onOpenProfile) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(userName.take(1), color = c.accentSoft, fontWeight = FontWeight.ExtraBold) }
                }
            }

            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(30.dp)) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Halo(size = 96.dp)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("82%", color = c.ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                            Text("batería", color = c.mute, fontSize = 11.sp)
                        }
                    }
                    Column {
                        Text("Tus lentes", color = c.ink, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Conectados", color = c.ok, fontSize = 14.sp)
                    }
                }
            }

            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp)) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Mic, "Hablar con Lía", tint = c.accentSoft) }
                    Column {
                        Text("Lía te escucha", color = c.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("Di «llévame a la Alameda»", color = c.mute, fontSize = 13.5.sp)
                    }
                }
            }

            Row(Modifier.fillMaxWidth().height(170.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassCard(Modifier.weight(1f).fillMaxSize(), shape = RoundedCornerShape(30.dp, 30.dp, 30.dp, 12.dp), onClick = onOpenMap) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.Bottom) {
                        Text("Ir a la Alameda", color = c.accentSoft, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        Text("12 min a pie", color = c.mute, fontSize = 13.sp)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassCard(Modifier.fillMaxWidth().weight(1f)) { Text("Frente a mí", color = c.ink, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp)) }
                    GlassCard(Modifier.fillMaxWidth().weight(1f)) { Text("Compartir ubicación", color = c.ink, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp)) }
                }
            }
        }
    }
}
