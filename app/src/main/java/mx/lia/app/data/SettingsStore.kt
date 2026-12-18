package mx.lia.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import mx.lia.app.BuildConfig
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDs by preferencesDataStore(name = "settings")

enum class CameraKind(val label: String, val detail: String, val available: Boolean) {
    RAYBAN("Ray-Ban Meta", "Bluetooth, la conexión principal", false),
    GOPRO("GoPro", "Wi-Fi", false),
    DJI("DJI", "Wi-Fi", false),
    WIFI("Cámara Wi-Fi", "Red local (MJPEG)", true),
    PHONE("Cámara del celular", "Lista para usar", true),
}

enum class AppRole { USER, COMPANION }

data class Settings(
    val userName: String = "",
    val onboardingDone: Boolean = false,
    val camera: CameraKind = CameraKind.PHONE,
    val wifiCameraUrl: String = "http://192.168.1.50:8080/video",
    val volume: Float = 0.7f,
    val voiceRate: Float = 1.05f,
    val vibration: Boolean = true,
    val obstacleAlerts: Boolean = true,
    val language: String = "es-MX",
    val role: AppRole = AppRole.USER,
    val shareLocation: Boolean = false,
    val shareCamera: Boolean = false,
    val pairCode: String = "",
    // Integraciones y claves configurables desde el celular
    val mapsApiKey: String = "",
    val mapsKeyValidated: Boolean = false,
    val supabaseUrl: String = "",
    val supabaseAnonKey: String = "",
    val emergencyPhone: String = "",
    // Calibración de visión (Fase 2)
    val verticalFovDeg: Float = 55f,
    val minConfidence: Float = 0.50f,
    val urgentDistanceM: Float = 1.5f,
    // Permisos persistentes de Lía Familia
    val famPermLocation: Boolean = true,
    val famPermRoutes: Boolean = true,
    val famPermSos: Boolean = true,
    val famPermCamera: Boolean = false,
    val linkedWalkerName: String = "",
) {
    fun effectiveMapsKey(): String {
        val local = mapsApiKey.trim()
        if (local.isNotBlank()) return local
        val built = BuildConfig.MAPS_API_KEY.trim()
        return if (built.isNotBlank() && built != "your_google_maps_api_key_here") built else ""
    }

    fun hasValidBuildMapsKey(): Boolean {
        val built = BuildConfig.MAPS_API_KEY.trim()
        return built.isNotBlank() && built != "your_google_maps_api_key_here"
    }

    fun hasSupabaseConfig(): Boolean =
        supabaseUrl.trim().startsWith("http") && supabaseAnonKey.trim().length > 15
}

@Singleton
class SettingsStore @Inject constructor(@ApplicationContext private val ctx: Context) {
    private val kName = stringPreferencesKey("name")
    private val kDone = booleanPreferencesKey("onboarding")
    private val kCam = stringPreferencesKey("camera")
    private val kUrl = stringPreferencesKey("wifi_url")
    private val kVol = floatPreferencesKey("volume")
    private val kRate = floatPreferencesKey("rate")
    private val kVib = booleanPreferencesKey("vibration")
    private val kAlerts = booleanPreferencesKey("alerts")
    private val kLang = stringPreferencesKey("lang")
    private val kRole = stringPreferencesKey("role")
    private val kShareLoc = booleanPreferencesKey("share_loc")
    private val kShareCam = booleanPreferencesKey("share_cam")
    private val kCode = stringPreferencesKey("pair_code")
    private val kMapsKey = stringPreferencesKey("maps_api_key")
    private val kMapsOk = booleanPreferencesKey("maps_key_validated")
    private val kSupaUrl = stringPreferencesKey("supabase_url")
    private val kSupaKey = stringPreferencesKey("supabase_anon_key")
    private val kEmergencyPhone = stringPreferencesKey("emergency_phone")
    private val kFov = floatPreferencesKey("vertical_fov_deg")
    private val kMinConf = floatPreferencesKey("min_confidence")
    private val kUrgentDist = floatPreferencesKey("urgent_distance_m")
    private val kFamLoc = booleanPreferencesKey("fam_perm_location")
    private val kFamRoutes = booleanPreferencesKey("fam_perm_routes")
    private val kFamSos = booleanPreferencesKey("fam_perm_sos")
    private val kFamCam = booleanPreferencesKey("fam_perm_camera")
    private val kWalker = stringPreferencesKey("linked_walker_name")

    val state: Flow<Settings> = ctx.settingsDs.data.map { p -> readFrom(p) }

    suspend fun update(block: (Settings) -> Settings) {
        ctx.settingsDs.edit { p ->
            val n = block(readFrom(p))
            p[kName] = n.userName
            p[kDone] = n.onboardingDone
            p[kCam] = n.camera.name
            p[kUrl] = n.wifiCameraUrl
            p[kVol] = n.volume
            p[kRate] = n.voiceRate
            p[kVib] = n.vibration
            p[kAlerts] = n.obstacleAlerts
            p[kLang] = n.language
            p[kRole] = n.role.name
            p[kShareLoc] = n.shareLocation
            p[kShareCam] = n.shareCamera
            p[kCode] = n.pairCode
            p[kMapsKey] = n.mapsApiKey
            p[kMapsOk] = n.mapsKeyValidated
            p[kSupaUrl] = n.supabaseUrl
            p[kSupaKey] = n.supabaseAnonKey
            p[kEmergencyPhone] = n.emergencyPhone
            p[kFov] = n.verticalFovDeg
            p[kMinConf] = n.minConfidence
            p[kUrgentDist] = n.urgentDistanceM
            p[kFamLoc] = n.famPermLocation
            p[kFamRoutes] = n.famPermRoutes
            p[kFamSos] = n.famPermSos
            p[kFamCam] = n.famPermCamera
            p[kWalker] = n.linkedWalkerName
        }
    }

    private fun readFrom(p: androidx.datastore.preferences.core.Preferences): Settings {
        val d = Settings()
        return Settings(
            userName = p[kName] ?: d.userName,
            onboardingDone = p[kDone] ?: d.onboardingDone,
            camera = p[kCam]?.let { runCatching { CameraKind.valueOf(it) }.getOrNull() } ?: d.camera,
            wifiCameraUrl = p[kUrl] ?: d.wifiCameraUrl,
            volume = p[kVol] ?: d.volume,
            voiceRate = p[kRate] ?: d.voiceRate,
            vibration = p[kVib] ?: d.vibration,
            obstacleAlerts = p[kAlerts] ?: d.obstacleAlerts,
            language = p[kLang] ?: d.language,
            role = p[kRole]?.let { runCatching { AppRole.valueOf(it) }.getOrNull() } ?: d.role,
            shareLocation = p[kShareLoc] ?: d.shareLocation,
            shareCamera = p[kShareCam] ?: d.shareCamera,
            pairCode = p[kCode] ?: d.pairCode,
            mapsApiKey = p[kMapsKey] ?: d.mapsApiKey,
            mapsKeyValidated = p[kMapsOk] ?: d.mapsKeyValidated,
            supabaseUrl = p[kSupaUrl] ?: d.supabaseUrl,
            supabaseAnonKey = p[kSupaKey] ?: d.supabaseAnonKey,
            emergencyPhone = p[kEmergencyPhone] ?: d.emergencyPhone,
            verticalFovDeg = p[kFov] ?: d.verticalFovDeg,
            minConfidence = p[kMinConf] ?: d.minConfidence,
            urgentDistanceM = p[kUrgentDist] ?: d.urgentDistanceM,
            famPermLocation = p[kFamLoc] ?: d.famPermLocation,
            famPermRoutes = p[kFamRoutes] ?: d.famPermRoutes,
            famPermSos = p[kFamSos] ?: d.famPermSos,
            famPermCamera = p[kFamCam] ?: d.famPermCamera,
            linkedWalkerName = p[kWalker] ?: d.linkedWalkerName,
        )
    }
}
