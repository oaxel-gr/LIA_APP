package mx.lia.app.ui.vision

import android.Manifest
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.lia.app.data.CameraKind
import mx.lia.app.domain.AlertEngine
import mx.lia.app.domain.Detection
import mx.lia.app.domain.Direction
import mx.lia.app.domain.Kind
import mx.lia.app.ui.VisionViewModel
import mx.lia.app.ui.components.Badge
import mx.lia.app.ui.components.CircleGlass
import mx.lia.app.ui.components.GlassButton
import mx.lia.app.ui.components.GlassCard
import mx.lia.app.ui.components.InfoBanner
import mx.lia.app.ui.components.LiaScreen
import mx.lia.app.ui.components.PearlButton
import mx.lia.app.ui.components.SectionLabel
import mx.lia.app.ui.components.StatTile
import mx.lia.app.ui.components.Tabs
import mx.lia.app.ui.components.rememberPermissionRequest
import mx.lia.app.ui.theme.Lia
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun Kind.color(c: mx.lia.app.ui.theme.LiaColors): Color = when {
    urgent -> c.danger
    hazard -> c.warn
    reference -> c.ok
    else -> c.accent
}

@Composable
fun VisionScreen(
    onSimulateAlert: () -> Unit,
    onProfile: () -> Unit,
    onOpenCalibration: () -> Unit = {},
    vm: VisionViewModel = hiltViewModel(),
) {
    val c = Lia.colors
    val s by vm.state.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }
    val ctx = LocalContext.current
    val hasCam = ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED
    var camGranted by remember { mutableStateOf(hasCam) }
    val ask = rememberPermissionRequest(arrayOf(Manifest.permission.CAMERA)) { camGranted = it[Manifest.permission.CAMERA] == true }

    LiaScreen("Visión", avatar = settings?.userName?.ifBlank { "L" } ?: "L", onAvatar = onProfile) {
        Tabs(listOf("En vivo", "Cámara", "Objetos", "Pruebas"), tab, { tab = it })
        if (!camGranted && settings?.camera == CameraKind.PHONE) {
            InfoBanner("Lía necesita permiso de cámara para ver lo que hay frente a ti.")
            PearlButton("Dar permiso de cámara", Modifier.fillMaxWidth()) { ask() }
        }
        when (tab) {
            0 -> LiveTab(vm, camGranted)
            1 -> CameraTab(vm, onOpenCalibration)
            2 -> ObjectsTab(vm)
            else -> TestsTab(vm, onSimulateAlert, onOpenCalibration)
        }
        if (s.error != null) InfoBanner(s.error!!, c.danger)
    }
}

/** Vista previa real de CameraX con cajas delimitadoras de ML Kit offline o MediaPipe (RF01–RF04). */
@Composable
private fun LiveTab(vm: VisionViewModel, camGranted: Boolean) {
    val c = Lia.colors
    val s by vm.state.collectAsStateWithLifecycle()
    val snapMsg by vm.snapMessage.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    val ctx = LocalContext.current
    val previewView = remember { PreviewView(ctx).apply { scaleType = PreviewView.ScaleType.FIT_CENTER; implementationMode = PreviewView.ImplementationMode.COMPATIBLE } }
    var muted by remember { mutableStateOf(vm.muted) }

    DisposableEffect(camGranted) {
        if (camGranted || vm.settings.value?.camera != CameraKind.PHONE) vm.start(owner, previewView.surfaceProvider)
        onDispose { vm.stop() }
    }

    GlassCard(Modifier.fillMaxWidth().height(420.dp), RoundedCornerShape(30.dp)) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(30.dp)).background(Color(0xFF0B0D14))) {
            AndroidView({ previewView }, Modifier.fillMaxSize())
            DetectionOverlay(s.detections, s.frameW, s.frameH)
            Row(Modifier.padding(12.dp).align(Alignment.TopStart), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Badge(if (s.running && !s.paused) "En vivo" else if (s.paused) "En pausa" else "Apagada", if (s.running) c.danger else c.mute)
                Badge("${s.fps} fps · ${s.latencyMs} ms", Color.White)
            }
            if (s.modelOk) {
                Text(s.modelStatus, color = Color.White.copy(0.85f), fontSize = 11.sp, modifier = Modifier.align(Alignment.BottomStart).padding(12.dp).background(Color.Black.copy(0.45f), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp))
            }
        }
    }
    if (!s.modelOk && s.running) InfoBanner(s.modelStatus)
    snapMsg?.let { InfoBanner(it, c.ok) }
    GlassCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Outlined.VolumeUp, null, tint = c.accentSoft)
            Column {
                Text("Lía dice", color = c.mute, fontSize = 12.sp)
                Text(s.said.ifBlank { "Todo despejado por ahora" }, color = c.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        RoundAction(if (s.paused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause, if (s.paused) "Seguir" else "Pausar") { vm.pause(!s.paused) }
        RoundAction(Icons.Outlined.PhotoCamera, "Capturar") { vm.capturePhoto() }
        RoundAction(Icons.Outlined.ReportProblem, "Falso") { vm.falseAlarm() }
        RoundAction(if (muted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp, if (muted) "Con voz" else "Silencio") { vm.toggleMute(); muted = vm.muted }
    }
}

@Composable
private fun RoundAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    val c = Lia.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CircleGlass(56.dp, onClick) { Icon(icon, label, tint = c.ink) }
        Text(label, color = c.mute, fontSize = 12.sp)
    }
}

@Composable
fun DetectionOverlay(dets: List<Detection>, frameW: Int, frameH: Int) {
    val c = Lia.colors
    if (frameW == 0 || frameH == 0) return
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val maxW = constraints.maxWidth.toFloat(); val maxH = constraints.maxHeight.toFloat()
        val scale = minOf(maxW / frameW, maxH / frameH)
        val iw = frameW * scale; val ih = frameH * scale
        val ox = (maxW - iw) / 2f; val oy = (maxH - ih) / 2f
        Canvas(Modifier.fillMaxSize()) {
            dets.filter { it.score >= 0.45f }.forEach { d ->
                val col = d.kind.color(c)
                val tl = Offset(ox + d.box.left * iw, oy + d.box.top * ih)
                drawRoundRect(col, tl, Size(d.box.width * iw, d.box.height * ih), androidx.compose.ui.geometry.CornerRadius(14f), style = Stroke(5f))
            }
        }
        dets.filter { it.score >= 0.45f }.forEach { d ->
            val col = d.kind.color(c)
            val x = ox + d.box.left * iw; val y = oy + d.box.top * ih
            with(androidx.compose.ui.platform.LocalDensity.current) {
                Text(
                    "${d.kind.es} · ${AlertEngine.metersToWords(d.distanceM).removePrefix("a ")}",
                    color = Color(0xFF0B0D14),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(start = x.toDp(), top = (y - 6f).coerceAtLeast(0f).toDp()).background(col, CircleShape).padding(horizontal = 9.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun CameraTab(vm: VisionViewModel, onOpenCalibration: () -> Unit) {
    val c = Lia.colors
    val settings by vm.settings.collectAsStateWithLifecycle()
    var wifiUrl by remember(settings?.wifiCameraUrl) { mutableStateOf(settings?.wifiCameraUrl.orEmpty()) }
    SectionLabel("Fuente de imagen")
    CameraKind.entries.forEach { k ->
        GlassCard(Modifier.fillMaxWidth(), onClick = { if (k.available) vm.chooseCamera(k) }) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Outlined.CameraAlt, null, tint = if (settings?.camera == k) c.accentSoft else c.mute)
                Column(Modifier.weight(1f)) {
                    Text(k.label, color = c.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(k.detail, color = c.mute, fontSize = 13.sp)
                }
                if (!k.available) Badge("Próximamente", c.warn) else if (settings?.camera == k) Badge("Activa", c.ok)
            }
        }
    }
    if (settings?.camera == CameraKind.WIFI) {
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(wifiUrl, { wifiUrl = it }, label = { Text("URL MJPEG de cámara Wi-Fi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                GlassButton("Guardar URL Wi-Fi", Modifier.fillMaxWidth()) { vm.updateWifiUrl(wifiUrl) }
            }
        }
    }
    GlassButton("Calibrar distancias y confianza", Modifier.fillMaxWidth(), onClick = onOpenCalibration)
    InfoBanner("ML Kit ya está integrado y funciona sin internet. Ray-Ban Meta, GoPro y DJI requieren SDK externo.", c.accent)
}

@Composable
private fun ObjectsTab(vm: VisionViewModel) {
    val c = Lia.colors
    val s by vm.state.collectAsStateWithLifecycle()
    GlassCard(Modifier.fillMaxWidth().height(250.dp), RoundedCornerShape(30.dp)) { Radar(s.detections) }
    if (s.detections.isEmpty()) Text(if (s.running) "No hay objetos a la vista." else "Enciende la cámara en la pestaña En vivo.", color = c.mute)
    s.detections.filter { it.score >= 0.45f }.take(6).forEach { d ->
        GlassCard(Modifier.fillMaxWidth(), RoundedCornerShape(20.dp)) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(d.kind.es, color = c.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(d.direction.spoken, color = c.mute, fontSize = 13.sp)
                }
                Text("${"%.1f".format(d.distanceM).removeSuffix(".0")} m", color = d.kind.color(c), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

/** Radar semicircular: izquierda / frente / derecha y qué tan lejos (RF04). */
@Composable
fun Radar(dets: List<Detection>, modifier: Modifier = Modifier.fillMaxSize()) {
    val c = Lia.colors
    Canvas(modifier) {
        val cx = size.width / 2f; val cy = size.height - 16f
        val r = minOf(size.width / 2f - 20f, size.height - 40f)
        listOf(0.33f, 0.66f, 1f).forEach { drawArc(c.line, 180f, 180f, false, Offset(cx - r * it, cy - r * it), Size(r * 2 * it, r * 2 * it), style = Stroke(2f)) }
        val cone = Path().apply { moveTo(cx, cy); lineTo(cx - r * 0.36f, cy - r * 0.93f); lineTo(cx + r * 0.36f, cy - r * 0.93f); close() }
        drawPath(cone, c.danger.copy(alpha = 0.12f))
        drawCircle(c.accent, 12f, Offset(cx, cy))
        dets.filter { it.score >= 0.45f }.forEach { d ->
            val ang = when (d.direction) { Direction.LEFT -> 215.0; Direction.CENTER -> 270.0; Direction.RIGHT -> 325.0 }
            val dist = (d.distanceM / 6f).coerceIn(0.12f, 1f) * r
            val x = cx + (Math.cos(Math.toRadians(ang)) * dist).toFloat(); val y = cy + (Math.sin(Math.toRadians(ang)) * dist).toFloat()
            drawCircle(d.kind.color(c).copy(alpha = 0.25f), 26f, Offset(x, y)); drawCircle(d.kind.color(c), 13f, Offset(x, y))
        }
    }
}

@Composable
private fun TestsTab(vm: VisionViewModel, onSimulateAlert: () -> Unit, onOpenCalibration: () -> Unit) {
    val c = Lia.colors
    val s by vm.state.collectAsStateWithLifecycle()
    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile("${s.latencyMs} ms", "Latencia", c.accentSoft, Modifier.weight(1f))
        StatTile("${s.fps}", "Cuadros/s", c.ok, Modifier.weight(1f))
        StatTile("${s.precisionPct}%", "Precisión", c.ink, Modifier.weight(1f))
    }
    Text("Detector activo: ${s.modelStatus}", color = c.mute, fontSize = 12.5.sp)
    SectionLabel("Avisos de esta prueba (${s.totalAlerts})")
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (s.announcements.isEmpty()) Text("Aún no hay avisos.", color = c.mute)
            s.announcements.take(8).forEach { (t, txt) ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(fmt.format(Date(t)), color = c.mute, fontSize = 12.5.sp)
                    Text(txt, color = c.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    PearlButton("Reiniciar prueba", Modifier.fillMaxWidth()) { vm.resetTest() }
    GlassButton("Calibrar FOV y confianza", Modifier.fillMaxWidth(), onClick = onOpenCalibration)
    GlassButton("Ver alerta de obstáculo", Modifier.fillMaxWidth(), onClick = onSimulateAlert)
    InfoBanner("Estas pruebas son controladas. Úsalas antes de caminar con Lía en la calle, siempre con tu bastón.", c.warn)
}
