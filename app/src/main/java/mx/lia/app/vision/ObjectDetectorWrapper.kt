package mx.lia.app.vision

import android.content.Context
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetector
import mx.lia.app.domain.BoxN
import mx.lia.app.domain.Detection
import mx.lia.app.domain.DirectionClassifier
import mx.lia.app.domain.DistanceEstimator
import mx.lia.app.domain.LabelMapper

/**
 * Detección en el dispositivo con MediaPipe. Busca `lia_detector.tflite` (modelo propio con puertas,
 * ventanas, banquetas y escalones) y, si no está, usa `efficientdet_lite0.tflite` (COCO: personas, muebles, vehículos).
 * Los modelos se descargan aparte: ver app/src/main/assets/LEEME_MODELOS.md
 */
class ObjectDetectorWrapper(private val ctx: Context) {
    sealed interface Status { data object Ready : Status; data class Missing(val msg: String) : Status; data class Failed(val msg: String) : Status }

    private var detector: ObjectDetector? = null
    var modelName: String = ""; private set

    fun load(): Status {
        val name = listOf("lia_detector.tflite", "efficientdet_lite0.tflite").firstOrNull { exists(it) }
            ?: return Status.Missing("Falta el modelo. Copia efficientdet_lite0.tflite en app/src/main/assets/ (ver LEEME_MODELOS.md).")
        return try {
            val opts = ObjectDetector.ObjectDetectorOptions.builder()
                .setBaseOptions(BaseOptions.builder().setModelAssetPath(name).build())
                .setRunningMode(RunningMode.IMAGE).setMaxResults(10).setScoreThreshold(0.4f).build()
            detector = ObjectDetector.createFromOptions(ctx, opts); modelName = name; Status.Ready
        } catch (e: Exception) { Status.Failed(e.message ?: "No se pudo iniciar el detector") }
    }

    private fun exists(n: String) = runCatching { ctx.assets.open(n).close(); true }.getOrDefault(false)

    fun detect(frame: Frame): List<Detection> {
        val d = detector ?: return emptyList()
        val bmp = frame.bitmap
        val result = d.detect(BitmapImageBuilder(bmp).build())
        val w = bmp.width.toFloat(); val h = bmp.height.toFloat()
        return result.detections().mapNotNull { det ->
            val cat = det.categories().firstOrNull() ?: return@mapNotNull null
            val kind = LabelMapper.map(cat.categoryName()) ?: return@mapNotNull null
            val r = det.boundingBox()
            val box = BoxN((r.left / w).coerceIn(0f, 1f), (r.top / h).coerceIn(0f, 1f), (r.right / w).coerceIn(0f, 1f), (r.bottom / h).coerceIn(0f, 1f))
            Detection(kind, cat.categoryName(), cat.score(), box, DirectionClassifier.classify(box), DistanceEstimator.estimate(kind, box))
        }.sortedBy { it.distanceM }
    }

    fun close() { detector?.close(); detector = null }
}
