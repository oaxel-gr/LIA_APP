package mx.lia.app.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import mx.lia.app.data.CameraKind
import mx.lia.app.ui.SettingsViewModel
import mx.lia.app.ui.components.GlassCard
import mx.lia.app.ui.components.Halo
import mx.lia.app.ui.components.InfoBanner
import mx.lia.app.ui.components.LiaBackground
import mx.lia.app.ui.components.PearlButton
import mx.lia.app.ui.components.CircleGlass
import mx.lia.app.ui.components.neededPermissions
import mx.lia.app.ui.components.rememberPermissionRequest
import mx.lia.app.ui.theme.Lia
import androidx.compose.material.icons.automirrored.outlined.ArrowBack

@Composable
private fun Page(onBack: (() -> Unit)?, cta: String, enabled: Boolean = true, onCta: () -> Unit, body: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val c = Lia.colors
    LiaBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (onBack != null) CircleGlass(46.dp, onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver", tint = c.ink) } else Spacer(Modifier.height(46.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp), content = body)
            PearlButton(cta, Modifier.fillMaxWidth(), onClick = { if (enabled) onCta() })
        }
    }
}

@Composable
fun WelcomeScreen(onNext: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val c = Lia.colors
    var name by remember { mutableStateOf("") }
    Page(null, "Comenzar", name.isNotBlank(), onCta = { vm.update { it.copy(userName = name.trim()) }; onNext() }) {
        Spacer(Modifier.height(30.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Halo(size = 190.dp, stroke = 8.dp) }
        Text("Hola, soy Lía", color = c.ink, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text("Camina tranquilo. Yo te aviso lo que hay frente a ti.", color = c.mute, fontSize = 16.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                Text("¿Cómo te llamo?", color = c.mute, fontSize = 12.sp)
                BasicTextField(name, { name = it }, singleLine = true, textStyle = TextStyle(color = c.ink, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold), cursorBrush = SolidColor(c.accent), modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun PermissionsScreen(onBack: () -> Unit, onNext: () -> Unit) {
    val c = Lia.colors
    var done by remember { mutableStateOf(false) }
    val ask = rememberPermissionRequest(neededPermissions()) { done = true; onNext() }
    Page(onBack, if (done) "Seguir" else "Permitir todo", onCta = { if (done) onNext() else ask() }) {
        Text("Para cuidarte necesito cuatro permisos", color = c.ink, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
        Text("Puedes cambiarlos cuando quieras en los ajustes del celular.", color = c.mute, fontSize = 15.sp)
        listOf(
            Triple(Icons.Outlined.Bluetooth, "Bluetooth" to "Para conectar tus lentes", Unit),
            Triple(Icons.Outlined.CameraAlt, "Cámara" to "Para ver lo que hay frente a ti", Unit),
            Triple(Icons.Outlined.Mic, "Micrófono" to "Para escuchar tus peticiones", Unit),
            Triple(Icons.Outlined.Place, "Ubicación" to "Para guiarte y compartirla si tú quieres", Unit),
        ).forEach { (icon, t, _) ->
            GlassCard(Modifier.fillMaxWidth(), RoundedCornerShape(22.dp)) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(icon, null, tint = c.accentSoft)
                    Column { Text(t.first, color = c.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp); Text(t.second, color = c.mute, fontSize = 13.sp) }
                }
            }
        }
    }
}

@Composable
fun ChooseCameraScreen(onBack: () -> Unit, onNext: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val c = Lia.colors
    val s by vm.state.collectAsStateWithLifecycle()
    Page(onBack, "Conectar", onCta = onNext) {
        Text("Elige tu cámara", color = c.ink, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
        Text("Lía funciona con cualquiera de estas.", color = c.mute, fontSize = 15.sp)
        CameraKind.entries.forEach { k ->
            val sel = s?.camera == k
            GlassCard(Modifier.fillMaxWidth(), RoundedCornerShape(24.dp), onClick = { vm.update { it.copy(camera = k) } }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(k.label, color = c.ink, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Text(k.detail + if (!k.available) " · próximamente" else "", color = c.mute, fontSize = 13.sp)
                    }
                    Icon(if (sel) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, null, tint = if (sel) c.accent else c.mute)
                }
            }
        }
        if (s?.camera?.available == false) InfoBanner("Esa cámara aún no está disponible. Puedes seguir y usar la del celular mientras tanto.")
    }
}

@Composable
fun ConnectionScreen(onDone: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val c = Lia.colors
    val s by vm.state.collectAsStateWithLifecycle()
    var step by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { repeat(3) { delay(700); step = it + 1 } }
    val effective = if (s?.camera?.available == false) "Cámara del celular" else s?.camera?.label ?: ""
    Page(null, "Entrar", step >= 3, onCta = { vm.update { it.copy(onboardingDone = true, camera = if (!it.camera.available) CameraKind.PHONE else it.camera) }; onDone() }) {
        Box(Modifier.fillMaxWidth().padding(top = 20.dp), contentAlignment = Alignment.Center) { Halo(size = 200.dp, stroke = 8.dp) }
        Text(if (step >= 3) "Listo, ${s?.userName.orEmpty()}" else "Conectando…", color = c.ink, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(if (step >= 3) "Usaremos: $effective" else "Un momento", color = c.mute, fontSize = 16.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        GlassCard(Modifier.fillMaxWidth(), RoundedCornerShape(26.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("Bluetooth", "Cámara", "Audio").forEachIndexed { i, t ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t, color = c.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (step > i) Icon(Icons.Outlined.CheckCircle, null, tint = c.ok)
                    }
                }
            }
        }
    }
}
