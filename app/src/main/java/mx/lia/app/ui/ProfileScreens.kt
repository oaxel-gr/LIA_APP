package mx.lia.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.lia.app.data.AppRole
import mx.lia.app.ui.components.Avatar
import mx.lia.app.ui.components.GlassButton
import mx.lia.app.ui.components.GlassCard
import mx.lia.app.ui.components.InfoBanner
import mx.lia.app.ui.components.LiaScreen
import mx.lia.app.ui.components.LiaSwitch
import mx.lia.app.ui.components.SettingRow
import mx.lia.app.ui.theme.Lia

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onAppearance: () -> Unit,
    onDevices: () -> Unit,
    onContacts: () -> Unit,
    onPrivacy: () -> Unit,
    onApiSettings: () -> Unit,
    onCompanion: () -> Unit,
    vm: SettingsViewModel = hiltViewModel(),
) {
    val c = Lia.colors
    val s by vm.state.collectAsStateWithLifecycle()
    val st = s ?: return
    var name by remember(st.userName) { mutableStateOf(st.userName) }
    val mapsLabel = when {
        st.mapsKeyValidated -> "Maps OK"
        st.effectiveMapsKey().isNotBlank() -> "Guardada"
        else -> "Configurar"
    }
    LiaScreen("Perfil", onBack = onBack, bottomSpace = false) {
        GlassCard(Modifier.fillMaxWidth(), androidx.compose.foundation.shape.RoundedCornerShape(28.dp)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Avatar(name.ifBlank { "L" }, size = 54)
                Column {
                    Text("Cómo te llamo", color = c.mute, fontSize = 12.sp)
                    BasicTextField(name, { name = it; vm.update { x -> x.copy(userName = it) } }, singleLine = true, textStyle = TextStyle(color = c.ink, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold), cursorBrush = SolidColor(c.accent))
                }
            }
        }
        GlassCard(Modifier.fillMaxWidth()) {
            Column {
                SettingRow(Icons.Outlined.Key, "Claves e integraciones", mapsLabel, onClick = onApiSettings, trailing = { Chevron() })
                SettingRow(Icons.Outlined.Palette, "Apariencia", "Colores y cristal", onClick = onAppearance, trailing = { Chevron() })
                SettingRow(Icons.Outlined.Mic, "Voz de Lía", "%.1fx".format(st.voiceRate), trailing = {
                    Slider(st.voiceRate, { v -> vm.update { it.copy(voiceRate = v) } }, valueRange = 0.7f..1.5f, modifier = Modifier.padding(start = 8.dp).fillMaxWidth(0.4f), colors = sliderColors())
                })
                SettingRow(Icons.AutoMirrored.Outlined.VolumeUp, "Volumen", trailing = {
                    Slider(st.volume, { v -> vm.update { it.copy(volume = v) } }, modifier = Modifier.fillMaxWidth(0.45f), colors = sliderColors())
                })
                SettingRow(Icons.Outlined.Language, "Idioma", "Español (MX)")
                SettingRow(Icons.Outlined.Notifications, "Avisos de obstáculos", trailing = { LiaSwitch(st.obstacleAlerts) { v -> vm.update { it.copy(obstacleAlerts = v) } } })
                SettingRow(Icons.Outlined.Vibration, "Vibración", trailing = { LiaSwitch(st.vibration) { v -> vm.update { it.copy(vibration = v) } } })
                SettingRow(Icons.Outlined.Bluetooth, "Dispositivos", st.camera.label, onClick = onDevices, trailing = { Chevron() })
                SettingRow(Icons.Outlined.Group, "Contactos de confianza", onClick = onContacts, trailing = { Chevron() })
                SettingRow(Icons.Outlined.Security, "Privacidad", onClick = onPrivacy, trailing = { Chevron() })
            }
        }
        GlassButton("Entrar como acompañante (Lía Familia)", Modifier.fillMaxWidth()) { vm.update { it.copy(role = AppRole.COMPANION) }; onCompanion() }
        InfoBanner("Prototipo en desarrollo. Complementa tu bastón, no lo sustituye.", c.warn)
    }
}

@Composable private fun Chevron() = Icon(Icons.Outlined.ChevronRight, null, tint = Lia.colors.mute)

@Composable private fun sliderColors() = SliderDefaults.colors(thumbColor = Lia.colors.accent, activeTrackColor = Lia.colors.accent, inactiveTrackColor = Lia.colors.glassHigh)

@Composable
fun PrivacyScreen(onBack: () -> Unit, vm: SharingViewModel = hiltViewModel()) {
    val c = Lia.colors
    val s by vm.settings.collectAsStateWithLifecycle()
    LiaScreen("Privacidad", onBack = onBack, bottomSpace = false) {
        Text("Tú decides qué comparte Lía y con quién. Puedes cortar todo cuando quieras.", color = c.mute, fontSize = 15.sp)
        GlassCard(Modifier.fillMaxWidth()) { Column {
            SettingRow(Icons.Outlined.Security, "Compartir ubicación en vivo", trailing = { LiaSwitch(s?.shareLocation == true) { vm.setSharing(it) } })
            SettingRow(Icons.Outlined.Mic, "Permitir ver mi cámara (versión futura)", trailing = { LiaSwitch(s?.shareCamera == true) { vm.setShareCamera(it) } })
        } }
        InfoBanner("La imagen de la cámara se analiza en tu celular. Lía no envía fotos ni video a ningún servidor en esta versión.", c.accent)
    }
}

@Composable
fun ContactsScreen(onBack: () -> Unit, vm: SharingViewModel = hiltViewModel()) {
    val c = Lia.colors
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    var n by remember { mutableStateOf("") }; var p by remember { mutableStateOf("") }
    LiaScreen("Contactos de confianza", onBack = onBack, bottomSpace = false) {
        contacts.forEach { ct -> GlassCard(Modifier.fillMaxWidth()) { Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(ct.name, color = c.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp); Text(ct.phone ?: "", color = c.mute, fontSize = 13.sp) }
            androidx.compose.material3.TextButton({ vm.removeContact(ct.id) }) { Text("Quitar") }
        } } }
        androidx.compose.material3.OutlinedTextField(n, { n = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        androidx.compose.material3.OutlinedTextField(p, { p = it }, label = { Text("Teléfono") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        GlassButton("Agregar", Modifier.fillMaxWidth()) { if (n.isNotBlank()) { vm.addContact(n.trim(), p.trim()); n = ""; p = "" } }
    }
}
