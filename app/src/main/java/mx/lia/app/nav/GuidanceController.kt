package mx.lia.app.nav

import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import mx.lia.app.audio.Speaker
import mx.lia.app.data.RouteDao
import mx.lia.app.data.RouteEntity
import mx.lia.app.data.SettingsStore
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

data class GuidanceState(
    val active: Boolean = false, val loading: Boolean = false, val error: String? = null,
    val route: WalkRoute? = null, val stepIndex: Int = 0, val remainingM: Int = 0, val etaMin: Int = 0,
    val me: LatLng? = null, val speedKmh: Float = 0f, val arrived: Boolean = false,
)

/** Calcula la ruta, sigue tu posición y avisa por voz cada paso (RF06 + Fase 3). */
@Singleton
class GuidanceController @Inject constructor(
    private val speaker: Speaker,
    private val routes: RouteDao,
    private val settingsStore: SettingsStore,
) {
    private val _s = MutableStateFlow(GuidanceState())
    val state: StateFlow<GuidanceState> = _s
    private var spokenPre = -1
    private var startedAt = 0L

    suspend fun begin(from: LatLng, destination: String) {
        _s.update { it.copy(loading = true, error = null, arrived = false) }
        val apiKey = settingsStore.state.first().effectiveMapsKey()
        NavigationService.walkingRoute(from, destination, apiKey).fold(
            onSuccess = { r ->
                spokenPre = -1; startedAt = System.currentTimeMillis()
                _s.value = GuidanceState(active = true, route = r, remainingM = r.distanceM, etaMin = (r.durationS + 59) / 60, me = from)
                speaker.say("Listo. ${r.destination} está a ${(r.durationS + 59) / 60} minutos caminando. ${r.steps.firstOrNull()?.instruction.orEmpty()}")
            },
            onFailure = { e -> _s.value = GuidanceState(error = e.message ?: "No pude calcular la ruta", me = from); speaker.say(e.message ?: "No pude calcular la ruta") },
        )
    }

    suspend fun finish(completed: Boolean) {
        val r = _s.value.route
        if (r != null) routes.insert(RouteEntity(startedAt = startedAt, destination = r.destination, distanceM = r.distanceM, durationS = r.durationS, finished = completed))
        _s.value = GuidanceState()
        if (!completed) speaker.say("Ruta cancelada")
    }

    suspend fun onLocation(p: LatLng, speedMs: Float) {
        val st = _s.value
        val r = st.route
        if (!st.active || r == null) { _s.update { it.copy(me = p, speedKmh = speedMs * 3.6f) }; return }
        var idx = st.stepIndex
        val step = r.steps.getOrNull(idx)
        if (step != null) {
            val d = NavigationService.distance(p, step.end)
            if (d < 20f) {
                idx++
                spokenPre = -1
                val next = r.steps.getOrNull(idx)
                if (next == null) { _s.update { it.copy(arrived = true, me = p) }; speaker.say("Llegaste a ${r.destination}", urgent = true); finish(true); return }
                speaker.say(next.instruction)
            } else if (d < 45f && spokenPre != idx) {
                spokenPre = idx
                r.steps.getOrNull(idx + 1)?.let { speaker.say("En ${d.toInt()} metros. ${it.instruction}") }
            }
        }
        val remaining = r.steps.drop(idx).sumOf { it.distanceM }
        _s.update { it.copy(me = p, stepIndex = idx, remainingM = remaining, etaMin = ((remaining / 1.2f) / 60f).toInt().coerceAtLeast(1), speedKmh = speedMs * 3.6f) }
    }
}
