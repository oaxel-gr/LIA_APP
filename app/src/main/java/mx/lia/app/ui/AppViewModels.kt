package mx.lia.app.ui

import android.content.Context
import android.location.Location
import androidx.camera.core.Preview
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mx.lia.app.assistant.VoiceListener
import mx.lia.app.audio.Speaker
import mx.lia.app.data.AlertLogDao
import mx.lia.app.data.ApiValidators
import mx.lia.app.data.AppRole
import mx.lia.app.data.CameraKind
import mx.lia.app.data.ContactDao
import mx.lia.app.data.ContactEntity
import mx.lia.app.data.MessageDao
import mx.lia.app.data.MessageEntity
import mx.lia.app.data.PlaceDao
import mx.lia.app.data.PlaceEntity
import mx.lia.app.data.RouteDao
import mx.lia.app.data.Settings
import mx.lia.app.data.SettingsStore
import mx.lia.app.data.ValidationResult
import mx.lia.app.domain.IntentParser
import mx.lia.app.domain.LiaIntent
import mx.lia.app.location.LocationTracker
import mx.lia.app.nav.GuidanceController
import mx.lia.app.sharing.SharedState
import mx.lia.app.sharing.SharingRepository
import mx.lia.app.util.DeviceUtils
import mx.lia.app.vision.VisionEngine
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val store: SettingsStore,
    private val speaker: Speaker,
    private val engine: VisionEngine,
) : ViewModel() {
    val state: StateFlow<Settings?> = store.state.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val _mapsCheck = MutableStateFlow<ValidationResult?>(null)
    val mapsCheck: StateFlow<ValidationResult?> = _mapsCheck
    private val _supabaseCheck = MutableStateFlow<ValidationResult?>(null)
    val supabaseCheck: StateFlow<ValidationResult?> = _supabaseCheck
    private val _checkingMaps = MutableStateFlow(false)
    val checkingMaps: StateFlow<Boolean> = _checkingMaps
    private val _checkingSupabase = MutableStateFlow(false)
    val checkingSupabase: StateFlow<Boolean> = _checkingSupabase

    fun update(block: (Settings) -> Settings) {
        viewModelScope.launch {
            store.update(block)
            val n = store.state.first()
            speaker.vibrationEnabled = n.vibration
            speaker.rate = n.voiceRate
            engine.alertsEnabled = n.obstacleAlerts
            engine.applyCalibration(n.verticalFovDeg, n.minConfidence, n.urgentDistanceM)
        }
    }

    fun validateAndSaveMapsKey(rawKey: String) {
        viewModelScope.launch {
            _checkingMaps.value = true
            val res = ApiValidators.validateMapsApiKey(rawKey)
            _mapsCheck.value = res
            store.update { it.copy(mapsApiKey = rawKey.trim(), mapsKeyValidated = res.ok) }
            _checkingMaps.value = false
        }
    }

    fun validateAndSaveSupabase(url: String, anonKey: String) {
        viewModelScope.launch {
            _checkingSupabase.value = true
            val res = ApiValidators.validateSupabase(url, anonKey)
            _supabaseCheck.value = res
            store.update { it.copy(supabaseUrl = url.trim(), supabaseAnonKey = anonKey.trim()) }
            _checkingSupabase.value = false
        }
    }

    fun silenceSpeakerFor30s() {
        speaker.muteFor(30_000L)
    }

    fun clearChecks() {
        _mapsCheck.value = null
        _supabaseCheck.value = null
    }
}

@HiltViewModel
class VisionViewModel @Inject constructor(
    private val engine: VisionEngine,
    private val store: SettingsStore,
    private val speaker: Speaker,
    alertDao: AlertLogDao,
) : ViewModel() {
    val state = engine.state
    val settings: StateFlow<Settings?> = store.state.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val log = alertDao.recent(40).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val _snapMsg = MutableStateFlow<String?>(null)
    val snapMessage: StateFlow<String?> = _snapMsg

    fun start(owner: LifecycleOwner, previewProvider: Preview.SurfaceProvider?) {
        val s = settings.value ?: Settings()
        speaker.vibrationEnabled = s.vibration
        speaker.rate = s.voiceRate
        engine.alertsEnabled = s.obstacleAlerts
        engine.applyCalibration(s.verticalFovDeg, s.minConfidence, s.urgentDistanceM)
        engine.start(owner, s.camera, s.wifiCameraUrl, previewProvider)
    }

    fun stop() = engine.stop()
    fun pause(p: Boolean) = engine.setPaused(p)
    fun falseAlarm() = engine.markLastFalse()
    fun resetTest() = engine.resetMetrics()
    fun chooseCamera(c: CameraKind) { viewModelScope.launch { store.update { it.copy(camera = c) } } }
    fun updateWifiUrl(url: String) { viewModelScope.launch { store.update { it.copy(wifiCameraUrl = url.trim()) } } }
    fun toggleMute() { speaker.muted = !speaker.muted }
    val muted get() = speaker.muted

    fun capturePhoto() {
        viewModelScope.launch {
            engine.captureSnapshot().fold(
                onSuccess = { name -> _snapMsg.value = "Captura guardada: $name" },
                onFailure = { e -> _snapMsg.value = e.message ?: "No se pudo guardar la captura" },
            )
        }
    }

    fun clearSnapMessage() { _snapMsg.value = null }
}

data class ChatLine(val fromUser: Boolean, val text: String)

@HiltViewModel
class AssistantViewModel @Inject constructor(
    private val voice: VoiceListener,
    private val speaker: Speaker,
    private val engine: VisionEngine,
    private val guidance: GuidanceController,
    private val tracker: LocationTracker,
    private val sharing: SharingRepository,
    private val placeDao: PlaceDao,
    private val msgDao: MessageDao,
) : ViewModel() {
    val messages = msgDao.all().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val places = placeDao.all().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val listening = voice.listening
    val partial = voice.partial
    private var lastReply = ""

    fun listen() {
        speaker.stop()
        voice.start(onFinal = { send(it) }, onError = { viewModelScope.launch { reply(it, speak = false) } })
    }

    fun send(text: String) {
        viewModelScope.launch {
            msgDao.insert(MessageEntity(at = System.currentTimeMillis(), fromUser = true, text = text))
            handle(IntentParser.parse(text))
        }
    }

    private suspend fun reply(t: String, speak: Boolean = true) {
        lastReply = t
        msgDao.insert(MessageEntity(at = System.currentTimeMillis(), fromUser = false, text = t))
        if (speak) speaker.say(t)
    }

    private suspend fun here(): LatLng? = kotlinx.coroutines.suspendCancellableCoroutine { c ->
        tracker.lastKnown { c.resume(it?.let { l -> LatLng(l.latitude, l.longitude) }) { } }
    }

    private suspend fun handle(i: LiaIntent) {
        when (i) {
            is LiaIntent.NavigateTo -> {
                val saved = placeDao.byName(i.destination)
                val me = here() ?: return reply("No tengo tu ubicación todavía. Revisa el permiso de ubicación.")
                reply("Buscando la ruta a ${i.destination}…")
                if (saved != null) guidance.begin(me, "${saved.lat},${saved.lng}") else guidance.begin(me, i.destination)
            }
            LiaIntent.WhatsAhead -> reply(engine.describeSurroundings())
            is LiaIntent.SavePlace -> {
                val me = here() ?: return reply("No tengo tu ubicación para guardar este lugar.")
                val name = i.name ?: "Lugar ${System.currentTimeMillis() % 1000}"
                placeDao.upsert(PlaceEntity(name = name, lat = me.latitude, lng = me.longitude))
                reply("Guardé este lugar como $name.")
            }
            LiaIntent.StopNavigation -> guidance.finish(false)
            LiaIntent.Repeat -> if (lastReply.isNotBlank()) speaker.say(lastReply) else reply("Todavía no he dicho nada.")
            LiaIntent.ShareLocation -> { sharing.setSharing(true); reply("Estoy compartiendo tu ubicación con tu persona de confianza.") }
            LiaIntent.StopSharing -> { sharing.setSharing(false); reply("Dejé de compartir tu ubicación.") }
            LiaIntent.Sos -> {
                val me = here()
                sharing.sendSos(me?.latitude, me?.longitude)
                reply("Avisé a tu persona de confianza. Si es urgente, llama al 911.")
            }
            LiaIntent.Where -> reply(here()?.let { "Estás en ${"%.5f".format(it.latitude)}, ${"%.5f".format(it.longitude)}." } ?: "Todavía no tengo tu ubicación.")
            LiaIntent.Mute -> { speaker.muted = true; msgDao.insert(MessageEntity(at = System.currentTimeMillis(), fromUser = false, text = "Voz en silencio.")) }
            LiaIntent.Unmute -> { speaker.muted = false; reply("Aquí estoy de nuevo.") }
            is LiaIntent.Unknown -> reply("No entendí «${i.text}». Prueba con: llévame a la Alameda, qué hay frente a mí, o guarda este lugar como casa.")
        }
    }

    fun deletePlace(id: Long) { viewModelScope.launch { placeDao.delete(id) } }
    fun clearChat() { viewModelScope.launch { msgDao.clear() } }
    override fun onCleared() { voice.stop() }
}

@HiltViewModel
class MapViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val guidance: GuidanceController,
    private val tracker: LocationTracker,
    private val sharing: SharingRepository,
    private val settingsStore: SettingsStore,
    routeDao: RouteDao,
    placeDao: PlaceDao,
) : ViewModel() {
    val state = guidance.state
    val settings: StateFlow<Settings?> = settingsStore.state.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val recentRoutes = routeDao.recent().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val places = placeDao.all().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private var job: Job? = null

    fun batteryPercent(): Int = DeviceUtils.batteryPercent(ctx)

    fun startTracking() {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            tracker.updates().collect { l: Location ->
                val p = LatLng(l.latitude, l.longitude)
                guidance.onLocation(p, l.speed)
                val st = guidance.state.value
                sharing.push(
                    SharedState(
                        lat = l.latitude,
                        lng = l.longitude,
                        speedKmh = l.speed * 3.6f,
                        battery = batteryPercent(),
                        status = if (st.active) "Caminando" else "Detenido",
                        destination = st.route?.destination,
                        updatedAt = System.currentTimeMillis(),
                    )
                )
            }
        }
    }

    fun stopTracking() { job?.cancel() }
    fun go(from: LatLng, destination: String) { viewModelScope.launch { guidance.begin(from, destination) } }
    fun cancel() { viewModelScope.launch { guidance.finish(false) } }
    fun lastKnown(cb: (LatLng?) -> Unit) = tracker.lastKnown { cb(it?.let { l -> LatLng(l.latitude, l.longitude) }) }
}

@HiltViewModel
class SharingViewModel @Inject constructor(
    private val repo: SharingRepository,
    private val store: SettingsStore,
    private val contactDao: ContactDao,
    private val tracker: LocationTracker,
) : ViewModel() {
    val watched = repo.watched
    val alerts = repo.alerts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val sharing = repo.sharing
    val isCloudConnected = repo.isCloudConnected
    val cloudError = repo.lastCloudError
    val contacts = contactDao.all().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val settings: StateFlow<Settings?> = store.state.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val _msg = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _msg

    fun newCode() {
        viewModelScope.launch {
            val c = repo.createPairCode()
            store.update { it.copy(pairCode = c) }
        }
    }

    fun setSharing(on: Boolean) { viewModelScope.launch { repo.setSharing(on); store.update { it.copy(shareLocation = on) } } }
    fun setShareCamera(on: Boolean) { viewModelScope.launch { store.update { it.copy(shareCamera = on) } } }

    fun sos() {
        viewModelScope.launch {
            tracker.lastKnown { loc ->
                viewModelScope.launch { repo.sendSos(loc?.latitude, loc?.longitude) }
            }
        }
    }

    fun pair(code: String) {
        viewModelScope.launch {
            repo.pair(code).fold(
                onSuccess = { walker ->
                    store.update { it.copy(linkedWalkerName = walker) }
                    _msg.value = "Vinculado con $walker"
                },
                onFailure = { _msg.value = it.message },
            )
        }
    }

    fun unpair() { viewModelScope.launch { repo.unpair(); store.update { it.copy(linkedWalkerName = "") } } }
    fun addContact(name: String, phone: String) { viewModelScope.launch { contactDao.upsert(ContactEntity(name = name, phone = phone, pairCode = null)) } }
    fun removeContact(id: Long) { viewModelScope.launch { contactDao.delete(id) } }
    fun setRole(r: AppRole) { viewModelScope.launch { store.update { it.copy(role = r) } } }
    fun updateFamPerm(location: Boolean? = null, routes: Boolean? = null, sos: Boolean? = null, camera: Boolean? = null) {
        viewModelScope.launch {
            store.update {
                it.copy(
                    famPermLocation = location ?: it.famPermLocation,
                    famPermRoutes = routes ?: it.famPermRoutes,
                    famPermSos = sos ?: it.famPermSos,
                    famPermCamera = camera ?: it.famPermCamera,
                )
            }
        }
    }
    fun lastKnown(cb: (LatLng?) -> Unit) = tracker.lastKnown { cb(it?.let { l -> LatLng(l.latitude, l.longitude) }) }
    fun clearMessage() { _msg.value = null }
}
