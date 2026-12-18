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
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDs by preferencesDataStore(name = "settings")

enum class CameraKind(val label: String, val detail: String, val available: Boolean) {
    RAYBAN("Ray-Ban Meta", "Bluetooth, la conexión principal", false),
    GOPRO("GoPro", "Wi-Fi", false),
    DJI("DJI", "Wi-Fi", false),
    WIFI("Cámara Wi-Fi", "Red local (MJPEG)", true),
    PHONE("Cámara del celular", "Para pruebas", true),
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
)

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

    val state: Flow<Settings> = ctx.settingsDs.data.map { p ->
        val d = Settings()
        Settings(
            userName = p[kName] ?: d.userName,
            onboardingDone = p[kDone] ?: d.onboardingDone,
            camera = p[kCam]?.let { runCatching { CameraKind.valueOf(it) }.getOrNull() } ?: d.camera,
            wifiCameraUrl = p[kUrl] ?: d.wifiCameraUrl,
            volume = p[kVol] ?: d.volume, voiceRate = p[kRate] ?: d.voiceRate,
            vibration = p[kVib] ?: d.vibration, obstacleAlerts = p[kAlerts] ?: d.obstacleAlerts,
            language = p[kLang] ?: d.language,
            role = p[kRole]?.let { runCatching { AppRole.valueOf(it) }.getOrNull() } ?: d.role,
            shareLocation = p[kShareLoc] ?: d.shareLocation, shareCamera = p[kShareCam] ?: d.shareCamera,
            pairCode = p[kCode] ?: d.pairCode,
        )
    }

    suspend fun update(block: (Settings) -> Settings) {
        // Lectura puntual del estado actual y escritura de todo (son pocos campos).
        var current = Settings()
        ctx.settingsDs.edit { p ->
            current = Settings(
                userName = p[kName] ?: "", onboardingDone = p[kDone] ?: false,
                camera = p[kCam]?.let { runCatching { CameraKind.valueOf(it) }.getOrNull() } ?: CameraKind.PHONE,
                wifiCameraUrl = p[kUrl] ?: Settings().wifiCameraUrl, volume = p[kVol] ?: 0.7f, voiceRate = p[kRate] ?: 1.05f,
                vibration = p[kVib] ?: true, obstacleAlerts = p[kAlerts] ?: true, language = p[kLang] ?: "es-MX",
                role = p[kRole]?.let { runCatching { AppRole.valueOf(it) }.getOrNull() } ?: AppRole.USER,
                shareLocation = p[kShareLoc] ?: false, shareCamera = p[kShareCam] ?: false, pairCode = p[kCode] ?: "",
            )
            val n = block(current)
            p[kName] = n.userName; p[kDone] = n.onboardingDone; p[kCam] = n.camera.name; p[kUrl] = n.wifiCameraUrl
            p[kVol] = n.volume; p[kRate] = n.voiceRate; p[kVib] = n.vibration; p[kAlerts] = n.obstacleAlerts
            p[kLang] = n.language; p[kRole] = n.role.name; p[kShareLoc] = n.shareLocation; p[kShareCam] = n.shareCamera; p[kCode] = n.pairCode
        }
    }
}
