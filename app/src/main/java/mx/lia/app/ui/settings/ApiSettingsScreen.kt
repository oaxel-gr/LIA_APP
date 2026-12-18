package mx.lia.app.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.lia.app.ui.SettingsViewModel
import mx.lia.app.ui.components.Badge
import mx.lia.app.ui.components.GlassButton
import mx.lia.app.ui.components.GlassCard
import mx.lia.app.ui.components.InfoBanner
import mx.lia.app.ui.components.LiaScreen
import mx.lia.app.ui.components.PearlButton
import mx.lia.app.ui.components.SectionLabel
import mx.lia.app.ui.theme.Lia
import mx.lia.app.util.DeviceUtils

/** Pantalla dedicada para configurar y validar API keys, Supabase, WhatsApp SOS y calibración de visión. */
@Composable
fun ApiSettingsScreen(
    onBack: () -> Unit,
    vm: SettingsViewModel = hiltViewModel(),
) {
    val c = Lia.colors
    val ctx = LocalContext.current
    val s by vm.state.collectAsStateWithLifecycle()
    val st = s ?: return
    val mapsCheck by vm.mapsCheck.collectAsStateWithLifecycle()
    val supabaseCheck by vm.supabaseCheck.collectAsStateWithLifecycle()
    val checkingMaps by vm.checkingMaps.collectAsStateWithLifecycle()
    val checkingSupa by vm.checkingSupabase.collectAsStateWithLifecycle()

    var mapsKey by remember(st.mapsApiKey) { mutableStateOf(st.mapsApiKey) }
    var showMapsKey by remember { mutableStateOf(false) }
    var showMapsGuide by remember { mutableStateOf(false) }

    var supaUrl by remember(st.supabaseUrl) { mutableStateOf(st.supabaseUrl) }
    var supaKey by remember(st.supabaseAnonKey) { mutableStateOf(st.supabaseAnonKey) }
    var showSupaKey by remember { mutableStateOf(false) }

    var emergencyPhone by remember(st.emergencyPhone) { mutableStateOf(st.emergencyPhone) }
    var waStatus by remember { mutableStateOf<String?>(null) }

    val effectiveMapsSet = st.effectiveMapsKey().isNotBlank()

    LiaScreen("Claves e integraciones", subtitle = "Configura desde el celular", onBack = onBack, bottomSpace = false) {
        InfoBanner(
            "Todas las claves se guardan solo en tu celular (DataStore). Puedes probar Lía sin claves y activar cada servicio cuando estés listo.",
            c.accent,
        )

        // -------- Google Maps API --------
        SectionLabel("Google Maps y rutas")
        GlassCard(Modifier.fillMaxWidth(), RoundedCornerShape(26.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Map, null, tint = c.accentSoft)
                    Text("API Key de Google Maps", color = c.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Badge(
                        text = when {
                            st.mapsKeyValidated -> "Validada"
                            effectiveMapsSet -> "Guardada"
                            else -> "Pendiente"
                        },
                        color = when {
                            st.mapsKeyValidated -> c.ok
                            effectiveMapsSet -> c.accentSoft
                            else -> c.warn
                        },
                    )
                }
                OutlinedTextField(
                    value = mapsKey,
                    onValueChange = { mapsKey = it },
                    label = { Text("AIzaSy...") },
                    singleLine = true,
                    visualTransformation = if (showMapsKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton({ showMapsKey = !showMapsKey }) {
                            Icon(if (showMapsKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, "Mostrar clave", tint = c.mute)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("maps_api_key_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PearlButton(
                        text = if (checkingMaps) "Validando…" else "Validar y guardar",
                        modifier = Modifier.weight(1f).testTag("validate_maps_button"),
                    ) {
                        if (!checkingMaps) vm.validateAndSaveMapsKey(mapsKey)
                    }
                    if (checkingMaps) CircularProgressIndicator(color = c.accent)
                }
                mapsCheck?.let { r ->
                    InfoBanner("${r.title}: ${r.detail}", if (r.ok) c.ok else c.danger)
                }
                if (!st.hasValidBuildMapsKey()) {
                    Text(
                        "Nota: el mapa visual de Google requiere la clave también al compilar el APK (Secrets → MAPS_API_KEY). La clave que guardes aquí sí activa de inmediato el cálculo de rutas a pie y la guía por voz.",
                        color = c.mute,
                        fontSize = 12.5.sp,
                    )
                }
                TextButton(onClick = { showMapsGuide = !showMapsGuide }) {
                    Icon(if (showMapsGuide) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null)
                    Text(if (showMapsGuide) "Ocultar guía" else "¿Cómo obtener mi API Key?")
                }
                AnimatedVisibility(showMapsGuide) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("1. Entra a console.cloud.google.com y crea un proyecto.", color = c.ink, fontSize = 13.sp)
                        Text("2. Activa la facturación (Google incluye crédito mensual gratuito).", color = c.ink, fontSize = 13.sp)
                        Text("3. En APIs y servicios → Biblioteca, habilita «Maps SDK for Android» y «Directions API».", color = c.ink, fontSize = 13.sp)
                        Text("4. En Credenciales → Crear credenciales → Clave de API, pégala aquí arriba y pulsa «Validar y guardar».", color = c.ink, fontSize = 13.sp)
                    }
                }
            }
        }

        // -------- WhatsApp / Emergencia SOS --------
        SectionLabel("Emergencia y WhatsApp SOS")
        GlassCard(Modifier.fillMaxWidth(), RoundedCornerShape(26.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Phone, null, tint = c.ok)
                    Text("Contacto principal SOS", color = c.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Badge(if (st.emergencyPhone.isNotBlank()) "Listo" else "Opcional", if (st.emergencyPhone.isNotBlank()) c.ok else c.mute)
                }
                Text(
                    "Usa enlaces oficiales de WhatsApp (wa.me) y marcador del sistema, sin necesitar permisos SMS ni APIs de pago.",
                    color = c.mute,
                    fontSize = 13.sp,
                )
                OutlinedTextField(
                    value = emergencyPhone,
                    onValueChange = { emergencyPhone = it },
                    label = { Text("Teléfono con lada (ej. +524421234567)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("emergency_phone_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassButton("Guardar número", Modifier.weight(1f)) {
                        vm.update { it.copy(emergencyPhone = emergencyPhone.trim()) }
                        waStatus = "Número guardado."
                    }
                    GlassButton("Probar WhatsApp", Modifier.weight(1f)) {
                        val ok = DeviceUtils.openWhatsApp(ctx, emergencyPhone, "Prueba de alerta desde Lía.")
                        waStatus = if (ok) "Abriendo WhatsApp…" else "No se encontró WhatsApp instalado."
                    }
                }
                waStatus?.let { InfoBanner(it, c.ok) }
            }
        }

        // -------- Supabase (Lía Familia en la nube) --------
        SectionLabel("Supabase · Lía Familia en la nube")
        GlassCard(Modifier.fillMaxWidth(), RoundedCornerShape(26.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Cloud, null, tint = c.accentSoft)
                    Text("Conexión opcional", color = c.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Badge(
                        if (st.hasSupabaseConfig()) "Configurada" else "Modo local",
                        if (st.hasSupabaseConfig()) c.ok else c.warn,
                    )
                }
                OutlinedTextField(
                    value = supaUrl,
                    onValueChange = { supaUrl = it },
                    label = { Text("Project URL (https://xxx.supabase.co)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("supabase_url_input"),
                )
                OutlinedTextField(
                    value = supaKey,
                    onValueChange = { supaKey = it },
                    label = { Text("Anon / Public Key") },
                    singleLine = true,
                    visualTransformation = if (showSupaKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton({ showSupaKey = !showSupaKey }) {
                            Icon(if (showSupaKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, "Mostrar anon key", tint = c.mute)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("supabase_key_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassButton(
                        text = if (checkingSupa) "Probando…" else "Probar y guardar",
                        modifier = Modifier.weight(1f).testTag("validate_supabase_button"),
                    ) {
                        if (!checkingSupa) vm.validateAndSaveSupabase(supaUrl, supaKey)
                    }
                    if (checkingSupa) CircularProgressIndicator(color = c.accent)
                }
                supabaseCheck?.let { r ->
                    InfoBanner("${r.title}: ${r.detail}", if (r.ok) c.ok else c.warn)
                }
            }
        }

        // -------- Calibración de visión (Fase 2) --------
        SectionLabel("Calibración de cámara y distancias")
        GlassCard(Modifier.fillMaxWidth(), RoundedCornerShape(26.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Tune, null, tint = c.accentSoft)
                    Text("Ajustes del detector", color = c.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Badge("ML Kit listo", c.ok)
                }
                Text("Campo de visión vertical: ${st.verticalFovDeg.toInt()}°", color = c.ink, fontSize = 14.sp)
                Slider(
                    value = st.verticalFovDeg,
                    onValueChange = { v -> vm.update { it.copy(verticalFovDeg = v) } },
                    valueRange = 35f..80f,
                    colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.glassHigh),
                )
                Text("Confianza mínima: ${(st.minConfidence * 100).toInt()}%", color = c.ink, fontSize = 14.sp)
                Slider(
                    value = st.minConfidence,
                    onValueChange = { v -> vm.update { it.copy(minConfidence = v) } },
                    valueRange = 0.35f..0.85f,
                    colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.glassHigh),
                )
                Text("Distancia alerta urgente: ${"%.1f".format(st.urgentDistanceM)} m", color = c.ink, fontSize = 14.sp)
                Slider(
                    value = st.urgentDistanceM,
                    onValueChange = { v -> vm.update { it.copy(urgentDistanceM = v) } },
                    valueRange = 1.0f..3.0f,
                    colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.glassHigh),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Key, null, tint = c.mute)
                    Text(
                        "Lía ya incluye detección offline con ML Kit. Si colocas un modelo propio `lia_detector.tflite` en `assets/`, lo usará automáticamente.",
                        color = c.mute,
                        fontSize = 12.5.sp,
                    )
                }
            }
        }
    }
}
