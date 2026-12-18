package mx.lia.app.ui.monitor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.lia.app.ui.SharingViewModel
import mx.lia.app.ui.components.Avatar
import mx.lia.app.ui.components.Badge
import mx.lia.app.ui.components.GlassButton
import mx.lia.app.ui.components.GlassCard
import mx.lia.app.ui.components.InfoBanner
import mx.lia.app.ui.components.LiaScreen
import mx.lia.app.ui.components.LiaSwitch
import mx.lia.app.ui.components.PearlButton
import mx.lia.app.ui.components.QrCodeImage
import mx.lia.app.ui.components.SectionLabel
import mx.lia.app.ui.components.SettingRow
import mx.lia.app.ui.theme.Lia
import mx.lia.app.util.DeviceUtils

/** Lado de quien camina: decide qué comparte y con quién (todo con su permiso). */
@Composable
fun MonitorScreen(onProfile: () -> Unit, vm: SharingViewModel = hiltViewModel()) {
    val c = Lia.colors
    val ctx = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val sharing by vm.sharing.collectAsStateWithLifecycle()
    val isCloud by vm.isCloudConnected.collectAsStateWithLifecycle()
    val cloudError by vm.cloudError.collectAsStateWithLifecycle()
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    var confirmSos by remember { mutableStateOf(false) }
    var consent by remember { mutableStateOf(false) }
    var addOpen by remember { mutableStateOf(false) }
    val name = settings?.userName?.ifBlank { "Tú" } ?: "Tú"
    val primaryPhone = settings?.emergencyPhone?.ifBlank { contacts.firstOrNull()?.phone.orEmpty() }.orEmpty()

    LiaScreen("Monitoreo", avatar = name, onAvatar = onProfile) {
        GlassCard(Modifier.fillMaxWidth(), RoundedCornerShape(26.dp)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Avatar(name, size = 52)
                Column(Modifier.weight(1f)) {
                    Text(name, color = c.ink, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text(if (sharing) "Tu persona de confianza te ve en vivo" else "No estás compartiendo", color = c.mute, fontSize = 13.sp)
                }
                Badge(if (isCloud) "Nube" else "Local", if (isCloud) c.ok else c.warn)
            }
        }
        cloudError?.let { InfoBanner(it, c.warn) }
        GlassCard(Modifier.fillMaxWidth()) {
            SettingRow(Icons.Outlined.Security, "Compartir mi ubicación", "Solo con tu permiso", trailing = {
                LiaSwitch(sharing) { on -> if (on) consent = true else vm.setSharing(false) }
            })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PearlButton("Invitar", Modifier.weight(1f)) { vm.newCode() }
            GlassButton("SOS", Modifier.weight(1f)) { confirmSos = true }
        }
        val pairCode = settings?.pairCode.orEmpty()
        if (pairCode.isNotBlank()) {
            GlassCard(Modifier.fillMaxWidth(), RoundedCornerShape(28.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    QrCodeImage(content = pairCode, size = 168.dp)
                    Text(pairCode, color = c.ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Tu acompañante puede escanear este QR o escribir el código en Lía Familia.", color = c.mute, fontSize = 13.sp)
                }
            }
        }
        SectionLabel("Personas de confianza")
        if (contacts.isEmpty()) Text("Aún no agregas a nadie.", color = c.mute)
        contacts.forEach { ct ->
            GlassCard(Modifier.fillMaxWidth(), RoundedCornerShape(22.dp)) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Avatar(ct.name, size = 40)
                    Column(Modifier.weight(1f)) {
                        Text(ct.name, color = c.ink, fontWeight = FontWeight.Bold)
                        Text(ct.phone ?: "", color = c.mute, fontSize = 13.sp)
                    }
                    TextButton({ vm.removeContact(ct.id) }) { Icon(Icons.Outlined.Delete, "Quitar", tint = c.mute) }
                }
            }
        }
        GlassButton("Agregar persona de confianza", Modifier.fillMaxWidth()) { addOpen = true }
        InfoBanner("Lía complementa tu bastón, no lo sustituye. En una emergencia real llama al 911.", c.warn)
    }

    if (consent) AlertDialog(
        onDismissRequest = { consent = false },
        title = { Text("¿Compartir tu ubicación?") },
        text = { Text("Tu persona de confianza verá dónde estás y hacia dónde caminas, en tiempo real. Puedes dejar de compartir cuando quieras.") },
        confirmButton = { TextButton({ vm.setSharing(true); consent = false }) { Text("Sí, compartir") } },
        dismissButton = { TextButton({ consent = false }) { Text("Ahora no") } },
    )
    if (confirmSos) AlertDialog(
        onDismissRequest = { confirmSos = false },
        icon = { Icon(Icons.Outlined.Warning, null) },
        title = { Text("¿Pedir ayuda?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Se registrará la alerta SOS y puedes abrir una llamada o enviar tu ubicación real por WhatsApp.")
                GlassButton("Enviar ubicación por WhatsApp", Modifier.fillMaxWidth()) {
                    vm.sos()
                    vm.lastKnown { loc ->
                        val link = loc?.let { DeviceUtils.mapsLocationLink(it.latitude, it.longitude) } ?: "(sin GPS aún)"
                        DeviceUtils.openWhatsApp(ctx, primaryPhone, "¡Necesito ayuda! Mi ubicación en Lía: $link")
                    }
                    confirmSos = false
                }
                GlassButton("Llamar (${primaryPhone.ifBlank { "911" }})", Modifier.fillMaxWidth()) {
                    vm.sos()
                    DeviceUtils.openDialer(ctx, primaryPhone.ifBlank { "911" })
                    confirmSos = false
                }
            }
        },
        confirmButton = { TextButton({ vm.sos(); confirmSos = false }) { Text("Solo registrar SOS") } },
        dismissButton = { TextButton({ confirmSos = false }) { Text("Cancelar") } },
    )
    if (addOpen) AddContactDialog({ addOpen = false }) { n, p -> vm.addContact(n, p); addOpen = false }
}

@Composable
private fun AddContactDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    var n by remember { mutableStateOf("") }; var p by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Persona de confianza") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(n, { n = it }, label = { Text("Nombre") }, singleLine = true)
                OutlinedTextField(p, { p = it }, label = { Text("Teléfono") }, singleLine = true)
            }
        },
        confirmButton = { TextButton({ if (n.isNotBlank()) onAdd(n.trim(), p.trim()) }) { Text("Agregar") } },
        dismissButton = { TextButton(onDismiss) { Text("Cerrar") } },
    )
}
