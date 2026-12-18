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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.ShareLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.lia.app.ui.MapViewModel
import mx.lia.app.ui.SettingsViewModel
import mx.lia.app.ui.SharingViewModel
import mx.lia.app.ui.components.Badge
import mx.lia.app.ui.components.Chip
import mx.lia.app.ui.components.GlassCard
import mx.lia.app.ui.components.Halo
import mx.lia.app.ui.components.InfoBanner
import mx.lia.app.ui.components.LiaBackground
import mx.lia.app.ui.theme.Lia
import mx.lia.app.util.DeviceUtils

@Composable
fun HomeScreen(
    userName: String = "Axel",
    onOpenMap: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenVision: () -> Unit,
    onOpenMonitor: () -> Unit,
    onOpenProfile: () -> Unit,
    settingsVm: SettingsViewModel = hiltViewModel(),
    mapVm: MapViewModel = hiltViewModel(),
    sharingVm: SharingViewModel = hiltViewModel(),
) {
    val c = Lia.colors
    val ctx = LocalContext.current
    val settings by settingsVm.state.collectAsStateWithLifecycle()
    val places by mapVm.places.collectAsStateWithLifecycle()
    val sharing by sharingVm.sharing.collectAsStateWithLifecycle()
    val battery = remember { DeviceUtils.batteryPercent(ctx) }
    val firstPlace = places.firstOrNull()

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
                GlassCard(Modifier.size(48.dp).testTag("profile_avatar_button"), shape = CircleShape, onClick = onOpenProfile) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(userName.take(1).uppercase(), color = c.accentSoft, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(30.dp), onClick = onOpenVision) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Halo(size = 96.dp)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$battery%", color = c.ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                            Text("batería", color = c.mute, fontSize = 11.sp)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(settings?.camera?.label ?: "Cámara del celular", color = c.ink, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                        Badge(if (settings?.camera?.available == true) "Lista · ML Kit offline" else "Próximamente", if (settings?.camera?.available == true) c.ok else c.warn)
                    }
                }
            }

            GlassCard(Modifier.fillMaxWidth().testTag("home_assistant_card"), shape = RoundedCornerShape(28.dp), onClick = onOpenAssistant) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Mic, "Hablar con Lía", tint = c.accentSoft)
                    }
                    Column {
                        Text("Lía te escucha", color = c.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("Di «llévame a…» o «¿qué hay frente a mí?»", color = c.mute, fontSize = 13.5.sp)
                    }
                }
            }

            Row(Modifier.fillMaxWidth().height(176.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassCard(
                    Modifier.weight(1f).fillMaxSize().testTag("home_map_card"),
                    shape = RoundedCornerShape(30.dp, 30.dp, 30.dp, 12.dp),
                    onClick = onOpenMap,
                ) {
                    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Icon(Icons.Outlined.Place, null, tint = c.accentSoft)
                        Column {
                            Text(firstPlace?.name ?: "Abrir mapa", color = c.accentSoft, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                            Text(if (firstPlace != null) "Toca para iniciar ruta" else "GPS y guía por voz", color = c.mute, fontSize = 13.sp)
                        }
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassCard(Modifier.fillMaxWidth().weight(1f).testTag("home_vision_card"), onClick = onOpenVision) {
                        Row(Modifier.fillMaxSize().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.CameraAlt, null, tint = c.accentSoft)
                            Text("Frente a mí", color = c.ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                    GlassCard(Modifier.fillMaxWidth().weight(1f).testTag("home_monitor_card"), onClick = onOpenMonitor) {
                        Row(Modifier.fillMaxSize().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.ShareLocation, null, tint = if (sharing) c.ok else c.mute)
                            Column {
                                Text("Compartir", color = c.ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(if (sharing) "En vivo" else "Apagado", color = if (sharing) c.ok else c.mute, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            if (places.isNotEmpty()) {
                Text("Lugares guardados", color = c.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(places) { p -> Chip(p.name, icon = Icons.Outlined.Place, onClick = onOpenMap) }
                }
            }

            InfoBanner("Prototipo en desarrollo. Complementa tu bastón, no lo sustituye.", c.warn)
        }
    }
}
