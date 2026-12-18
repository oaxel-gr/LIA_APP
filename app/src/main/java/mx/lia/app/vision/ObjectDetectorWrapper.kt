package mx.lia.app.vision

import android.content.Context
import com.google.android.gms.tasks.Tasks
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetector
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeler
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions as MlKitObjectOptions
import mx.lia.app.domain.BoxN
import mx.lia.app.domain.Detection
import mx.lia.app.domain.DirectionClassifier
import mx.lia.app.domain.DistanceEstimator
import mx.lia.app.domain.Kind
import mx.lia.app.domain.LabelMapper
import java.util.concurrent.TimeUnit

/**
 * Detector híbrido offline en el dispositivo:
 * 1) Si existe `lia_detector.tflite` o `efficientdet_lite0.tflite` en `assets/`, usa MediaPipe.
 * 2) Si no hay archivo `.tflite`, usa Google ML Kit Object Detection + Image Labeling integrados
 *    (funcionan 100% offline desde el primer arranque, sin descargar modelos manualmente).
 */
class ObjectDetectorWrapper(private val ctx: Context) {
    sealed interface Status {
        data object Ready : Status
        data class Missing(val msg: String) : Status
        data class Failed(val msg: String) : Status
    }

    private var mpDetector: ObjectDetector? = null
    private var mlDetector: com.google.mlkit.vision.objects.ObjectDetector? = null
    private var mlLabeler: ImageLabeler? = null
    private var usingMlKit = false
    var modelName: String = ""; private set

    fun load(): Status {
        val customModel = listOf("lia_detector.tflite", "efficientdet_lite0.tflite").firstOrNull { exists(it) }
        if (customModel != null) {
            return try {
                val opts = ObjectDetector.ObjectDetectorOptions.builder()
                    .setBaseOptions(BaseOptions.builder().setModelAssetPath(customModel).build())
                    .setRunningMode(RunningMode.IMAGE)
                    .setMaxResults(10)
                    .setScoreThreshold(0.4f)
                    .build()
                mpDetector = ObjectDetector.createFromOptions(ctx, opts)
                modelName = customModel
                usingMlKit = false
                Status.Ready
            } catch (e: Exception) {
                loadMlKitFallback(e.message)
            }
        }
        return loadMlKitFallback(null)
    }

    private fun loadMlKitFallback(reason: String?): Status {
        return try {
            val objOpts = MlKitObjectOptions.Builder()
                .setDetectorMode(MlKitObjectOptions.SINGLE_IMAGE_MODE)
                .enableMultipleObjects()
                .enableClassification()
                .build()
            mlDetector = ObjectDetection.getClient(objOpts)
            mlLabeler = ImageLabeling.getClient(
                ImageLabelerOptions.Builder().setConfidenceThreshold(0.55f).build()
            )
            usingMlKit = true
            modelName = if (reason == null) "ML Kit integrado (offline)" else "ML Kit integrado (respaldo)"
            Status.Ready
        } catch (e: Exception) {
            Status.Failed(e.message ?: "No se pudo iniciar el detector")
        }
    }

    private fun exists(n: String) = runCatching { ctx.assets.open(n).close(); true }.getOrDefault(false)

    fun detect(frame: Frame, minScore: Float = 0.45f): List<Detection> {
        return if (usingMlKit) detectWithMlKit(frame, minScore) else detectWithMediaPipe(frame, minScore)
    }

    private fun detectWithMediaPipe(frame: Frame, minScore: Float): List<Detection> {
        val d = mpDetector ?: return emptyList()
        val bmp = frame.bitmap
        val result = d.detect(BitmapImageBuilder(bmp).build())
        val w = bmp.width.toFloat(); val h = bmp.height.toFloat()
        return result.detections().mapNotNull { det ->
            val cat = det.categories().firstOrNull() ?: return@mapNotNull null
            if (cat.score() < minScore) return@mapNotNull null
            val kind = LabelMapper.map(cat.categoryName()) ?: return@mapNotNull null
            val r = det.boundingBox()
            val box = BoxN((r.left / w).coerceIn(0f, 1f), (r.top / h).coerceIn(0f, 1f), (r.right / w).coerceIn(0f, 1f), (r.bottom / h).coerceIn(0f, 1f))
            Detection(kind, cat.categoryName(), cat.score(), box, DirectionClassifier.classify(box), DistanceEstimator.estimate(kind, box))
        }.sortedBy { it.distanceM }
    }

    private fun detectWithMlKit(frame: Frame, minScore: Float): List<Detection> {
        val objDet = mlDetector ?: return emptyList()
        val bmp = frame.bitmap
        val image = InputImage.fromBitmap(bmp, 0)
        val w = bmp.width.toFloat()
        val h = bmp.height.toFloat()
        val results = mutableListOf<Detection>()

        val objects = runCatching { Tasks.await(objDet.process(image), 1500, TimeUnit.MILLISECONDS) }.getOrNull().orEmpty()
        for (obj in objects) {
            val r = obj.boundingBox
            val box = BoxN(
                (r.left / w).coerceIn(0f, 1f),
                (r.top / h).coerceIn(0f, 1f),
                (r.right / w).coerceIn(0f, 1f),
                (r.bottom / h).coerceIn(0f, 1f),
            )
            // Descartar cajas diminutas de ruido
            if (box.width < 0.06f || box.height < 0.06f) continue
            val bestLabel = obj.labels.maxByOrNull { it.confidence }
            val raw = bestLabel?.text?.takeIf { it.isNotBlank() } ?: "obstacle"
            val score = bestLabel?.confidence ?: 0.65f
            if (score < minScore && bestLabel != null) continue
            val kind = LabelMapper.map(raw) ?: Kind.OBSTACLE
            results.add(
                Detection(
                    kind = kind,
                    rawLabel = if (raw == "obstacle") "Objeto" else raw,
                    score = score.coerceAtLeast(0.55f),
                    box = box,
                    direction = DirectionClassifier.classify(box),
                    distanceM = DistanceEstimator.estimate(kind, box),
                )
            )
        }

        // Si no encontró cajas con etiqueta específica, usamos Image Labeling para contexto (puertas, escaleras, muebles, etc.)
        if (results.none { it.kind != Kind.OBSTACLE } && mlLabeler != null) {
            val labels = runCatching { Tasks.await(mlLabeler!!.process(image), 1000, TimeUnit.MILLISECONDS) }.getOrNull().orEmpty()
            val mapped = labels.firstOrNull { it.confidence >= maxOf(minScore, 0.62f) && LabelMapper.map(it.text) != null }
            if (mapped != null) {
                val kind = LabelMapper.map(mapped.text) ?: Kind.OBSTACLE
                val centerBox = BoxN(0.28f, 0.22f, 0.72f, 0.78f)
                results.add(
                    Detection(
                        kind = kind,
                        rawLabel = mapped.text,
                        score = mapped.confidence,
                        box = centerBox,
                        direction = DirectionClassifier.classify(centerBox),
                        distanceM = DistanceEstimator.estimate(kind, centerBox),
                    )
                )
            }
        }

        return results.sortedBy { it.distanceM }
    }

    fun close() {
        mpDetector?.close(); mpDetector = null
        mlDetector?.close(); mlDetector = null
        mlLabeler?.close(); mlLabeler = null
    }
}
