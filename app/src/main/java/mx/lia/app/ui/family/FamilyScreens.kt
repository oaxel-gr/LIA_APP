package mx.lia.app.ui.family

import android.Manifest
import androidx.camera.core.ExperimentalGetImage
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import mx.lia.app.sharing.FamilyAlert
import mx.lia.app.ui.SharingViewModel
import mx.lia.app.ui.components.Avatar
import mx.lia.app.ui.components.Badge
import mx.lia.app.ui.components.GlassButton
import mx.lia.app.ui.components.GlassCard
import mx.lia.app.ui.components.InfoBanner
import mx.lia.app.ui.components.LiaScreen
import mx.lia.app.ui.components.LiaSwitch
import mx.lia.app.ui.components.PearlButton
import mx.lia.app.ui.components.QrScannerDialog
import mx.lia.app.ui.components.SettingRow
import mx.lia.app.ui.components.StatTile
import mx.lia.app.ui.components.Tabs
import mx.lia.app.ui.components.rememberPermissionRequest
import mx.lia.app.ui.map.GpsRadarFallback
import mx.lia.app.ui.theme.Lia
import mx.lia.app.util.DeviceUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val hm = SimpleDateFormat("HH:mm", Locale.getDefault())

@Composable
private fun NotLinked(onLink: () -> Unit) {
    val c = Lia.colors
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Aún no sigues a nadie", color = c.ink, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text("Pídele a la persona su código QR o código de vinculación (se ve como LIA-1234).", color = c.mute, fontSize = 15.sp)
            PearlButton("Vincular", Modifier.fillMaxWidth(), onLink)
        }
    }
}

@Composable
fun FamHomeScreen(onLink: () -> Unit, onExit: () -> Unit, vm: SharingViewModel = hiltViewModel()) {
    val c = Lia.colors
    val w by vm.watched.collectAsStateWithLifecycle()
    val alerts by vm.alerts.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val isCloud by vm.isCloudConnected.collectAsStateWithLifecycle()
    val walker = settings?.linkedWalkerName?.ifBlank { "Caminante" } ?: "Caminante"

    LiaScreen(if (w != null) "$walker en camino" else "Lía Familia", subtitle = if (isCloud) "Nube conectada" else "Modo local", avatar = "R", onAvatar = onExit) {
        val s = w
        if (s == null) { NotLinked(onLink); return@LiaScreen }
        GlassCard(Modifier.fillMaxWidth(), RoundedCornerShape(30.dp)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Avatar(walker, size = 64)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(walker, color = c.ink, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                    Text(s.destination?.let { "Rumbo a $it" } ?: "Sin ruta activa", color = c.mute, fontSize = 13.5.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Badge(if (isCloud) "En vivo" else "Local", c.ok); Badge(s.status, c.ink) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("${s.battery}%", "Batería", c.ok, Modifier.weight(1f))
            StatTile("${"%.0f".format(s.speedKmh)} km/h", "Velocidad", c.ink, Modifier.weight(1f))
            StatTile(hm.format(Date(s.updatedAt)), "Actualizado", c.accentSoft, Modifier.weight(1f))
        }
        GlassButton("Desvincular", Modifier.fillMaxWidth()) { vm.unpair() }
        Text("Reciente", color = c.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        AlertList(alerts.take(3))
    }
}

@Composable
fun FamMapScreen(
    onLink: () -> Unit,
    onOpenApiSettings: () -> Unit = {},
    vm: SharingViewModel = hiltViewModel(),
) {
    val c = Lia.colors
    val ctx = LocalContext.current
    val w by vm.watched.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val s = w
    val walker = settings?.linkedWalkerName?.ifBlank { "Caminante" } ?: "Caminante"
    val phone = settings?.emergencyPhone?.ifBlank { contacts.firstOrNull()?.phone.orEmpty() }.orEmpty()
    val hasBuildMapKey = settings?.hasValidBuildMapsKey() == true
    val cam = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(LatLng(s?.lat ?: 20.5888, s?.lng ?: -100.3899), 16f) }
    LaunchedEffect(s?.lat, s?.lng) { if (s != null) cam.position = CameraPosition.fromLatLngZoom(LatLng(s.lat, s.lng), 16f) }

    Box(Modifier.fillMaxSize()) {
        if (hasBuildMapKey) {
            GoogleMap(Modifier.fillMaxSize(), cameraPositionState = cam, uiSettings = MapUiSettings(zoomControlsEnabled = false)) {
                if (s != null) Marker(MarkerState(LatLng(s.lat, s.lng)), title = walker)
            }
        } else {
            GpsRadarFallback(
                me = s?.let { LatLng(it.lat, it.lng) },
                speedKmh = s?.speedKmh ?: 0f,
                hasDirectionsKey = settings?.effectiveMapsKey()?.isNotBlank() == true,
                onOpenApiSettings = onOpenApiSettings,
            )
        }
        Column(Modifier.statusBarsPadding().padding(20.dp)) {
            if (s == null) NotLinked(onLink) else GlassCard(Modifier.fillMaxWidth(), RoundedCornerShape(22.dp)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("$walker · hace ${((System.currentTimeMillis() - s.updatedAt) / 1000).coerceAtLeast(0)} s", color = c.ink, fontWeight = FontWeight.Bold, fontSize = 15.5.sp, modifier = Modifier.weight(1f))
                    Badge("Ubicación", c.ok)
                }
            }
        }
        if (s != null) GlassCard(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = 92.dp).fillMaxWidth(), RoundedCornerShape(30.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Outlined.DirectionsWalk, null, tint = c.accentSoft)
                    Column {
                        Text(s.destination?.let { "Camina a $it" } ?: "Detenido", color = c.ink, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${"%.0f".format(s.speedKmh)} km/h", color = c.mute, fontSize = 13.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PearlButton("Llamar", Modifier.weight(1f)) { DeviceUtils.openDialer(ctx, phone.ifBlank { "911" }) }
                    GlassButton("WhatsApp", Modifier.weight(1f)) {
                        val link = DeviceUtils.mapsLocationLink(s.lat, s.lng)
                        DeviceUtils.openWhatsApp(ctx, phone, "Te estoy acompañando en Lía. ¿Todo bien? Ubicación: $link")
                    }
                }
            }
        }
    }
}

/** La cámara en vivo del acompañante es una versión futura (WebRTC): aquí está el diseño y el consentimiento. */
@Composable
fun FamCameraScreen() {
    val c = Lia.colors
    LiaScreen("Cámara en vivo") {
        Box(Modifier.fillMaxWidth().height(340.dp).background(Color(0xFF0B0D14), RoundedCornerShape(30.dp)), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.Shield, null, tint = c.warn)
                Badge("Fase 4 · WebRTC", c.warn)
                Text("Requiere permiso explícito del caminante", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Puede cortarla en cualquier momento", color = Color.White.copy(0.7f), fontSize = 13.sp)
            }
        }
        InfoBanner("La transmisión remota de video entre celulares (WebRTC) se habilita en la Fase 4 con servidor de señalización y consentimiento en vivo.", c.warn)
    }
}

@Composable
fun FamAlertsScreen(vm: SharingViewModel = hiltViewModel()) {
    val c = Lia.colors
    val alerts by vm.alerts.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }
    val filtered = when (tab) { 1 -> alerts.filter { it.type == "sos" || it.type == "obstacle" }; 2 -> alerts.filter { it.type == "route" }; else -> alerts }
    LiaScreen("Alertas", subtitle = "Hoy", avatar = "R") {
        Tabs(listOf("Todo", "Seguridad", "Rutas"), tab, { tab = it })
        if (alerts.none { it.type == "sos" }) InfoBanner("Sin alertas SOS hoy", c.ok)
        AlertList(filtered)
    }
}

@Composable
private fun AlertList(list: List<FamilyAlert>) {
    val c = Lia.colors
    list.forEach { a ->
        GlassCard(Modifier.fillMaxWidth(), RoundedCornerShape(22.dp)) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Icon(when (a.type) { "sos" -> Icons.Outlined.Warning; "obstacle" -> Icons.Outlined.Warning; else -> Icons.Outlined.Route }, null, tint = if (a.type == "sos") c.danger else c.accentSoft)
                Column(Modifier.weight(1f)) { Text(a.title, color = c.ink, fontWeight = FontWeight.Bold, fontSize = 15.5.sp); Text(a.detail, color = c.mute, fontSize = 13.sp) }
                Text(hm.format(Date(a.at)), color = c.mute, fontSize = 13.sp)
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
fun FamLinkScreen(onBack: () -> Unit, vm: SharingViewModel = hiltViewModel()) {
    val c = Lia.colors
    val ctx = LocalContext.current
    val msg by vm.message.collectAsStateWithLifecycle()
    val s by vm.settings.collectAsStateWithLifecycle()
    var code by remember { mutableStateOf("") }
    var showScanner by remember { mutableStateOf(false) }
    val hasCam = ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED
    val askCam = rememberPermissionRequest(arrayOf(Manifest.permission.CAMERA)) { if (it[Manifest.permission.CAMERA] == true) showScanner = true }

    LiaScreen("Vincular con caminante", onBack = onBack, bottomSpace = false) {
        GlassCard(Modifier.fillMaxWidth(), RoundedCornerShape(30.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Código de vinculación", color = c.mute, fontSize = 13.sp)
                OutlinedTextField(code, { code = it.uppercase() }, singleLine = true, placeholder = { Text("LIA-1234") }, modifier = Modifier.fillMaxWidth())
                GlassButton("Escanear código QR", Modifier.fillMaxWidth()) {
                    if (hasCam) showScanner = true else askCam()
                }
            }
        }
        msg?.let { InfoBanner(it, c.accent) }
        GlassCard(Modifier.fillMaxWidth()) {
            Column {
                SettingRow(Icons.Outlined.Place, "Ubicación en vivo", "Siempre que lo permita", trailing = { LiaSwitch(s?.famPermLocation != false) { vm.updateFamPerm(location = it) } })
                SettingRow(Icons.Outlined.Route, "Historial de rutas", "Últimos 7 días", trailing = { LiaSwitch(s?.famPermRoutes != false) { vm.updateFamPerm(routes = it) } })
                SettingRow(Icons.Outlined.Warning, "Alertas y SOS", "Aviso inmediato", trailing = { LiaSwitch(s?.famPermSos != false) { vm.updateFamPerm(sos = it) } })
                SettingRow(Icons.Outlined.Shield, "Cámara en vivo", "Fase 4 · WebRTC", trailing = { LiaSwitch(s?.famPermCamera == true) { vm.updateFamPerm(camera = it) } })
            }
        }
        PearlButton("Vincular", Modifier.fillMaxWidth()) { vm.pair(code) }
        if (s?.pairCode?.isNotBlank() == true) Text("Tu propio código si eres tú quien camina: ${s?.pairCode}", color = c.mute, fontSize = 12.5.sp)
    }

    if (showScanner) {
        QrScannerDialog(
            onScanned = { scanned ->
                showScanner = false
                code = scanned.uppercase()
                vm.pair(code)
            },
            onDismiss = { showScanner = false },
        )
    }
}
