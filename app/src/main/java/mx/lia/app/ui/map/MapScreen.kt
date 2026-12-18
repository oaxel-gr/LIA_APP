package mx.lia.app.ui.map

import android.Manifest
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TurnRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import mx.lia.app.ui.MapViewModel
import mx.lia.app.ui.components.Chip
import mx.lia.app.ui.components.GlassButton
import mx.lia.app.ui.components.GlassCard
import mx.lia.app.ui.components.InfoBanner
import mx.lia.app.ui.components.PearlButton
import mx.lia.app.ui.components.rememberPermissionRequest
import mx.lia.app.ui.theme.Lia

@Composable
fun MapScreen(vm: MapViewModel = hiltViewModel()) {
    val c = Lia.colors
    val g by vm.state.collectAsStateWithLifecycle()
    val places by vm.places.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) }
    val ask = rememberPermissionRequest(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) { granted = it.values.any { v -> v } }
    var query by remember { mutableStateOf("") }
    val cam = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(LatLng(20.5888, -100.3899), 15f) }

    DisposableEffect(granted) { if (granted) vm.startTracking(); onDispose { vm.stopTracking() } }
    val me = g.me
    androidx.compose.runtime.LaunchedEffect(me) { me?.let { cam.position = CameraPosition.fromLatLngZoom(it, 17f) } }

    Box(Modifier.fillMaxSize()) {
        GoogleMap(
            Modifier.fillMaxSize(), cameraPositionState = cam,
            properties = MapProperties(isMyLocationEnabled = granted),
            uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false),
        ) {
            g.route?.let { r ->
                Polyline(r.points, color = c.accent, width = 14f)
                r.points.lastOrNull()?.let { Marker(MarkerState(it), title = r.destination) }
            }
        }
        Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassCard(Modifier.fillMaxWidth(), RoundedCornerShape(22.dp)) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Search, null, tint = c.mute)
                    BasicTextField(
                        query, { query = it }, Modifier.weight(1f), singleLine = true,
                        textStyle = TextStyle(color = c.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold), cursorBrush = SolidColor(c.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { if (query.isNotBlank() && me != null) vm.go(me, query) }),
                        decorationBox = { inner -> if (query.isEmpty()) Text("¿A dónde vamos?", color = c.mute, fontSize = 16.sp); inner() },
                    )
                }
            }
            if (!g.active) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(places) { p -> Chip(p.name, onClick = { if (me != null) vm.go(me, "${p.lat},${p.lng}") }) }
            }
            if (!granted) { InfoBanner("Lía necesita tu ubicación para guiarte."); PearlButton("Dar permiso", Modifier.fillMaxWidth()) { ask() } }
        }
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = 92.dp)) {
            if (g.loading) GlassCard(Modifier.fillMaxWidth(), RoundedCornerShape(26.dp)) { Text("Buscando ruta…", color = c.ink, modifier = Modifier.padding(20.dp)) }
            g.error?.let { InfoBanner(it, c.danger) }
            val r = g.route
            if (g.active && r != null) {
                val step = r.steps.getOrNull(g.stepIndex)
                GlassCard(Modifier.fillMaxWidth(), RoundedCornerShape(30.dp)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Icon(Icons.Outlined.TurnRight, null, tint = c.accentSoft)
                            Column(Modifier.weight(1f)) {
                                Text(step?.instruction ?: "Sigue recto", color = c.ink, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                                Text("a ${r.destination}", color = c.mute, fontSize = 13.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${g.etaMin} min", color = c.ok, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                                Text("${g.remainingM} m", color = c.mute, fontSize = 13.sp)
                            }
                        }
                        GlassButton("Terminar ruta", Modifier.fillMaxWidth()) { vm.cancel() }
                    }
                }
            }
        }
    }
}
