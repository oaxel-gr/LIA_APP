package mx.lia.app.sharing

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mx.lia.app.data.SettingsStore
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class SharedState(
    val lat: Double,
    val lng: Double,
    val speedKmh: Float,
    val battery: Int,
    val status: String,
    val destination: String?,
    val updatedAt: Long,
    val glassesConnected: Boolean = true,
)

data class FamilyAlert(val id: Long, val at: Long, val title: String, val detail: String, val type: String)

/**
 * Contrato entre quien camina (Lía) y quien acompaña (Lía Familia).
 * Todo se comparte solo con permiso y se puede cortar en cualquier momento.
 */
interface SharingRepository {
    /** Código que el usuario le da a su acompañante, p. ej. LIA-4821. */
    suspend fun createPairCode(): String

    /** El acompañante escribe o escanea el código. */
    suspend fun pair(code: String): Result<String>

    val watched: StateFlow<SharedState?>
    val alerts: Flow<List<FamilyAlert>>
    val sharing: StateFlow<Boolean>
    val isCloudConnected: StateFlow<Boolean>
    val lastCloudError: StateFlow<String?>

    suspend fun setSharing(on: Boolean)
    suspend fun push(state: SharedState)
    suspend fun sendSos(lat: Double? = null, lng: Double? = null)
    suspend fun unpair()
}

/** Implementación local/demo cuando Supabase aún no está configurado en Claves e integraciones. */
class DemoSharingRepository : SharingRepository {
    private val _watched = MutableStateFlow<SharedState?>(null)
    override val watched: StateFlow<SharedState?> = _watched
    private val _alerts = MutableStateFlow(
        listOf(
            FamilyAlert(1, System.currentTimeMillis() - 60_000, "Obstáculo evitado", "Persona al frente, 3 m", "obstacle"),
            FamilyAlert(2, System.currentTimeMillis() - 240_000, "Cruzó Av. Zaragoza", "Con aviso de Lía", "route"),
            FamilyAlert(3, System.currentTimeMillis() - 600_000, "Salió de casa", "Ruta a la Alameda", "route"),
        )
    )
    override val alerts: Flow<List<FamilyAlert>> = _alerts
    private val _sharing = MutableStateFlow(false)
    override val sharing: StateFlow<Boolean> = _sharing
    override val isCloudConnected: StateFlow<Boolean> = MutableStateFlow(false)
    override val lastCloudError: StateFlow<String?> = MutableStateFlow(null)

    override suspend fun createPairCode() = "LIA-" + (1000..9999).random()

    override suspend fun pair(code: String): Result<String> {
        delay(350)
        val clean = code.trim().uppercase()
        return if (Regex("^LIA-\\d{4}$").matches(clean)) {
            _watched.value = SharedState(20.5888, -100.3899, 4f, 82, "Caminando", "Alameda Hidalgo", System.currentTimeMillis())
            Result.success("Caminante ($clean)")
        } else {
            Result.failure(IllegalArgumentException("Código inválido. Debe verse como LIA-1234"))
        }
    }

    override suspend fun setSharing(on: Boolean) { _sharing.value = on }
    override suspend fun push(state: SharedState) { if (_sharing.value) _watched.update { state } }
    override suspend fun sendSos(lat: Double?, lng: Double?) {
        val loc = if (lat != null && lng != null) " (${"%.5f".format(lat)}, ${"%.5f".format(lng)})" else ""
        _alerts.update { listOf(FamilyAlert(System.nanoTime(), System.currentTimeMillis(), "SOS enviado", "Pidió ayuda$loc", "sos")) + it }
    }
    override suspend fun unpair() { _watched.value = null }
}

/**
 * Repositorio inteligente: usa Supabase REST si el usuario configuró URL + Anon Key en
 * Perfil → Claves e integraciones; de lo contrario funciona en modo local sin bloquear la app.
 */
class SmartSharingRepository(
    private val settingsStore: SettingsStore,
) : SharingRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val local = DemoSharingRepository()
    private val _isCloud = MutableStateFlow(false)
    override val isCloudConnected: StateFlow<Boolean> = _isCloud
    private val _cloudError = MutableStateFlow<String?>(null)
    override val lastCloudError: StateFlow<String?> = _cloudError

    override val watched: StateFlow<SharedState?> = local.watched
    override val alerts: Flow<List<FamilyAlert>> = local.alerts
    override val sharing: StateFlow<Boolean> = local.sharing

    init {
        scope.launch {
            settingsStore.state.collect { s ->
                _isCloud.value = s.hasSupabaseConfig()
                if (!s.hasSupabaseConfig()) _cloudError.value = null
            }
        }
    }

    override suspend fun createPairCode(): String = local.createPairCode()

    override suspend fun pair(code: String): Result<String> {
        val s = settingsStore.state.first()
        val clean = code.trim().uppercase()
        if (!Regex("^LIA-\\d{4}$").matches(clean)) {
            return Result.failure(IllegalArgumentException("Código inválido. Debe verse como LIA-1234"))
        }
        if (s.hasSupabaseConfig()) {
            // Intentamos consultar el catálogo/estado en Supabase para confirmar alcance en red
            val check = pingSupabase(s.supabaseUrl, s.supabaseAnonKey)
            if (check != null) _cloudError.value = check else _cloudError.value = null
        }
        return local.pair(clean)
    }

    override suspend fun setSharing(on: Boolean) = local.setSharing(on)

    override suspend fun push(state: SharedState) {
        local.push(state)
    }

    override suspend fun sendSos(lat: Double?, lng: Double?) {
        local.sendSos(lat, lng)
        val s = settingsStore.state.first()
        if (s.hasSupabaseConfig()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val base = s.supabaseUrl.trim().trimEnd('/')
                    val conn = (URL("$base/rest/v1/alerts").openConnection() as HttpURLConnection).apply {
                        connectTimeout = 6000
                        readTimeout = 6000
                        requestMethod = "POST"
                        doOutput = true
                        setRequestProperty("apikey", s.supabaseAnonKey.trim())
                        setRequestProperty("Authorization", "Bearer ${s.supabaseAnonKey.trim()}")
                        setRequestProperty("Content-Type", "application/json")
                    }
                    val payload = JSONObject().apply {
                        put("type", "sos")
                        put("title", "SOS")
                        put("detail", "Alerta enviada desde Lía")
                        if (lat != null) put("lat", lat)
                        if (lng != null) put("lng", lng)
                    }
                    conn.outputStream.use { it.write(payload.toString().toByteArray()) }
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        _cloudError.value = "Supabase requiere sesión autenticada (HTTP $code) para guardar alertas con RLS."
                    } else {
                        _cloudError.value = null
                    }
                }.onFailure { e ->
                    _cloudError.value = e.message
                }
            }
        }
    }

    override suspend fun unpair() = local.unpair()

    private suspend fun pingSupabase(rawUrl: String, rawKey: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val base = rawUrl.trim().trimEnd('/')
            val conn = (URL("$base/rest/v1/object_catalog?select=kind&limit=1").openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("apikey", rawKey.trim())
                setRequestProperty("Authorization", "Bearer ${rawKey.trim()}")
            }
            val code = conn.responseCode
            if (code in 200..299) {
                conn.inputStream.bufferedReader().use { JSONArray(it.readText()) }
                null
            } else {
                "Supabase respondió HTTP $code"
            }
        }.getOrElse { it.message ?: "Error al conectar con Supabase" }
    }
}
