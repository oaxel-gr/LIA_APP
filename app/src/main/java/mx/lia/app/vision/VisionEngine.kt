package mx.lia.app.vision

import android.content.Context
import android.graphics.Bitmap
import androidx.camera.core.Preview
import androidx.lifecycle.LifecycleOwner
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mx.lia.app.audio.Speaker
import mx.lia.app.data.AlertLogDao
import mx.lia.app.data.AlertLogEntity
import mx.lia.app.data.CameraKind
import mx.lia.app.domain.AlertEngine
import mx.lia.app.domain.Announcement
import mx.lia.app.domain.Detection
import mx.lia.app.domain.DistanceEstimator
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

data class UrgentAlertInfo(
    val title: String,
    val detail: String,
    val metersLabel: String,
)

data class VisionState(
    val running: Boolean = false,
    val paused: Boolean = false,
    val source: String = "",
    val modelStatus: String = "Sin iniciar",
    val modelOk: Boolean = false,
    val detections: List<Detection> = emptyList(),
    val frameW: Int = 0,
    val frameH: Int = 0,
    val fps: Int = 0,
    val latencyMs: Int = 0,
    val said: String = "",
    val announcements: List<Pair<Long, String>> = emptyList(),
    val falseAlarms: Int = 0,
    val totalAlerts: Int = 0,
    val lastSnapshotPath: String? = null,
    val urgentAlert: UrgentAlertInfo? = null,
    val error: String? = null,
) {
    val precisionPct: Int get() = if (totalAlerts == 0) 100 else ((totalAlerts - falseAlarms) * 100 / totalAlerts)
}

/** Une cámara → detector (ML Kit offline o MediaPipe) → motor de avisos → voz (RF01–RF06). */
@Singleton
class VisionEngine @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val speaker: Speaker,
    private val logDao: AlertLogDao,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(VisionState())
    val state: StateFlow<VisionState> = _state
    private val alerts = AlertEngine()
    private val busy = AtomicBoolean(false)
    private var detector: ObjectDetectorWrapper? = null
    private var phone: PhoneCameraSource? = null
    private var mjpeg: MjpegSource? = null
    private var lastFrameAt = 0L
    private var fpsAvg = 0f
    private var lastLogId = 0L
    @Volatile private var lastBitmap: Bitmap? = null
    @Volatile var alertsEnabled = true
    @Volatile var minConfidence = 0.50f

    fun applyCalibration(fovDeg: Float, minConf: Float, urgentDistM: Float) {
        DistanceEstimator.verticalFovDeg = fovDeg.coerceIn(35f, 80f)
        minConfidence = minConf.coerceIn(0.30f, 0.85f)
        alerts.configure(minScore = minConfidence, urgentDistanceM = urgentDistM)
    }

    fun start(owner: LifecycleOwner?, camera: CameraKind, wifiUrl: String, previewProvider: Preview.SurfaceProvider?) {
        stop()
        speaker.init()
        val det = ObjectDetectorWrapper(ctx).also { detector = it }
        val status = det.load()
        _state.update {
            it.copy(
                running = true,
                paused = false,
                source = camera.label,
                modelOk = status is ObjectDetectorWrapper.Status.Ready,
                modelStatus = when (status) {
                    is ObjectDetectorWrapper.Status.Ready -> det.modelName
                    is ObjectDetectorWrapper.Status.Missing -> status.msg
                    is ObjectDetectorWrapper.Status.Failed -> status.msg
                },
                error = null,
            )
        }
        alerts.reset()
        when (camera) {
            CameraKind.PHONE -> if (owner != null) {
                PhoneCameraSource(ctx).also { phone = it }.start(owner, previewProvider, ::onFrame)
            }
            CameraKind.WIFI -> MjpegSource(wifiUrl).also { mjpeg = it }.start(::onFrame)
            else -> _state.update {
                it.copy(running = false, error = "${camera.label} todavía no está disponible. Usa la cámara del celular o Wi-Fi.")
            }
        }
    }

    fun stop() {
        phone?.stop(); phone = null
        mjpeg?.stop(); mjpeg = null
        detector?.close(); detector = null
        _state.update { it.copy(running = false, detections = emptyList(), fps = 0) }
    }

    fun setPaused(p: Boolean) {
        _state.update { it.copy(paused = p) }
        if (p) speaker.stop()
    }

    fun resetMetrics() {
        _state.update { it.copy(announcements = emptyList(), falseAlarms = 0, totalAlerts = 0, lastSnapshotPath = null) }
        alerts.reset()
    }

    /** Guarda un cuadro real como PNG en el almacenamiento interno de la app. */
    suspend fun captureSnapshot(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = lastBitmap ?: error("Enciende la cámara para poder capturar una imagen.")
            val dir = File(ctx.filesDir, "capturas").apply { mkdirs() }
            val file = File(dir, "lia_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 95, out) }
            _state.update { it.copy(lastSnapshotPath = file.absolutePath) }
            file.name
        }
    }

    /** El usuario (o quien prueba) marca que el último aviso fue falso (RNF05). */
    fun markLastFalse() {
        val id = lastLogId
        _state.update { if (it.totalAlerts > it.falseAlarms) it.copy(falseAlarms = it.falseAlarms + 1) else it }
        if (id != 0L) scope.launch { logDao.markFalse(id) }
    }

    /** Resumen para "¿qué hay frente a mí?" */
    fun describeSurroundings(): String {
        val d = _state.value.detections.filter { it.score >= minConfidence }
        if (!_state.value.running) return "La cámara está apagada. Abre Visión para encenderla."
        if (d.isEmpty()) return "No veo ningún obstáculo importante frente a ti."
        return d.take(4).joinToString(". ") { AlertEngine.phrase(it, false) }
    }

    private fun onFrame(f: Frame) {
        lastBitmap = f.bitmap
        if (_state.value.paused) return
        if (!busy.compareAndSet(false, true)) return // descartar cuadros si seguimos ocupados
        scope.launch {
            try {
                val t0 = System.nanoTime()
                val dets = detector?.detect(f, minScore = minConfidence).orEmpty()
                val ms = ((System.nanoTime() - t0) / 1_000_000).toInt()
                val now = System.currentTimeMillis()
                if (lastFrameAt != 0L) {
                    val inst = 1000f / (now - lastFrameAt).coerceAtLeast(1)
                    fpsAvg = if (fpsAvg == 0f) inst else fpsAvg * 0.8f + inst * 0.2f
                }
                lastFrameAt = now
                val a: Announcement? = if (alertsEnabled) alerts.process(dets, now) else null
                var newUrgent: UrgentAlertInfo? = null
                if (a != null) {
                    speaker.say(a.text, a.urgent)
                    val top = dets.firstOrNull()
                    if (a.urgent && top != null) {
                        newUrgent = UrgentAlertInfo(
                            title = "Hay ${top.kind.es.lowercase()} ${top.direction.spoken}",
                            detail = "Detectado con ${detector?.modelName ?: "Lía Visión"}.",
                            metersLabel = "${"%.1f".format(top.distanceM).removeSuffix(".0")} m",
                        )
                    }
                    lastLogId = logDao.insert(
                        AlertLogEntity(
                            at = now,
                            text = a.text,
                            kind = top?.kind?.name ?: "",
                            direction = top?.direction?.name ?: "",
                            distanceM = top?.distanceM ?: 0f,
                            urgent = a.urgent,
                        )
                    )
                }
                _state.update { s ->
                    s.copy(
                        detections = dets,
                        frameW = f.bitmap.width,
                        frameH = f.bitmap.height,
                        fps = fpsAvg.toInt(),
                        latencyMs = ms,
                        said = a?.text ?: s.said,
                        announcements = if (a != null) (listOf(now to a.text) + s.announcements).take(30) else s.announcements,
                        totalAlerts = s.totalAlerts + if (a != null) 1 else 0,
                        urgentAlert = newUrgent ?: s.urgentAlert,
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            } finally {
                busy.set(false)
            }
        }
    }
}
