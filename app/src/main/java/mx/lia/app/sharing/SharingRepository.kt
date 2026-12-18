package mx.lia.app.sharing

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

data class SharedState(
    val lat: Double, val lng: Double, val speedKmh: Float, val battery: Int,
    val status: String, val destination: String?, val updatedAt: Long, val glassesConnected: Boolean = true,
)
data class FamilyAlert(val id: Long, val at: Long, val title: String, val detail: String, val type: String)

/**
 * Contrato entre quien camina (Lía) y quien acompaña (Lía Familia).
 * Todo se comparte solo con permiso y se puede cortar en cualquier momento.
 * La implementación real (Supabase) está descrita en backend/README.md.
 */
interface SharingRepository {
    /** Código que el usuario le da a su acompañante, p. ej. LIA-4821. */
    suspend fun createPairCode(): String
    /** El acompañante escribe el código. */
    suspend fun pair(code: String): Result<String>
    val watched: StateFlow<SharedState?>
    val alerts: Flow<List<FamilyAlert>>
    val sharing: StateFlow<Boolean>
    suspend fun setSharing(on: Boolean)
    suspend fun push(state: SharedState)
    suspend fun sendSos()
    suspend fun unpair()
}

/** Implementación de demostración en memoria: sirve para ver las pantallas de Familia sin servidor. */
class DemoSharingRepository : SharingRepository {
    private val _watched = MutableStateFlow<SharedState?>(null)
    override val watched: StateFlow<SharedState?> = _watched
    private val _alerts = MutableStateFlow(listOf(
        FamilyAlert(1, System.currentTimeMillis() - 60_000, "Obstáculo evitado", "Persona al frente, 3 m", "obstacle"),
        FamilyAlert(2, System.currentTimeMillis() - 240_000, "Cruzó Av. Zaragoza", "Con aviso de Lía", "route"),
        FamilyAlert(3, System.currentTimeMillis() - 600_000, "Salió de casa", "Ruta a la Alameda", "route"),
    ))
    override val alerts: Flow<List<FamilyAlert>> = _alerts
    private val _sharing = MutableStateFlow(false)
    override val sharing: StateFlow<Boolean> = _sharing

    override suspend fun createPairCode() = "LIA-" + (1000..9999).random()
    override suspend fun pair(code: String): Result<String> {
        delay(600)
        return if (Regex("^LIA-\\d{4}$").matches(code.trim().uppercase())) {
            _watched.value = SharedState(20.5888, -100.3899, 4f, 82, "Caminando", "Alameda Hidalgo", System.currentTimeMillis())
            Result.success("Axel")
        } else Result.failure(IllegalArgumentException("Código inválido. Debe verse como LIA-1234"))
    }
    override suspend fun setSharing(on: Boolean) { _sharing.value = on }
    override suspend fun push(state: SharedState) { if (_sharing.value) _watched.update { state } }
    override suspend fun sendSos() { _alerts.update { listOf(FamilyAlert(System.nanoTime(), System.currentTimeMillis(), "SOS", "Pidió ayuda", "sos")) + it } }
    override suspend fun unpair() { _watched.value = null }
}
