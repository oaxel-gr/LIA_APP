package mx.lia.app.domain

import kotlin.math.tan

object DirectionClassifier {
    /** Tercios con una zona central un poco más ancha: lo que va por tu camino cuenta como "al frente". */
    const val LEFT_EDGE = 0.36f
    const val RIGHT_EDGE = 0.64f

    fun classify(box: BoxN): Direction = when {
        // Un objeto muy ancho que cruza el centro bloquea el paso aunque su centro esté a un lado.
        box.left < LEFT_EDGE && box.right > RIGHT_EDGE -> Direction.CENTER
        box.centerX < LEFT_EDGE -> Direction.LEFT
        box.centerX > RIGHT_EDGE -> Direction.RIGHT
        else -> Direction.CENTER
    }
}

object DistanceEstimator {
    /** Campo de visión vertical típico de un celular (grados). Los lentes pueden requerir otro valor. */
    var verticalFovDeg: Float = 55f

    /**
     * Distancia ≈ altura real / (fracción de alto en imagen × 2·tan(fov/2)).
     * Es aproximada; se redondea a 0.5 m para no aparentar precisión que no existe.
     */
    fun estimate(kind: Kind, box: BoxN): Float {
        val frac = box.height.coerceAtLeast(0.02f)
        val d = kind.realHeightM / (frac * 2f * tan(Math.toRadians(verticalFovDeg / 2.0)).toFloat())
        return (Math.round(d * 2f) / 2f).coerceIn(0.5f, 12f)
    }
}

object LabelMapper {
    /** Etiquetas COCO (modelo base) y de un modelo propio entrenado con puertas, ventanas y banquetas. */
    fun map(label: String): Kind? = when (label.trim().lowercase()) {
        "person" -> Kind.PERSON
        "car", "bus", "truck", "motorcycle", "bicycle", "train" -> Kind.VEHICLE
        "chair", "couch", "bed", "dining table", "bench", "tv", "refrigerator", "potted plant", "toilet", "sink", "suitcase" -> Kind.FURNITURE
        "dog", "cat", "horse" -> Kind.ANIMAL
        "traffic light", "stop sign", "fire hydrant", "parking meter" -> Kind.STREET_SIGN
        "pole", "bollard", "trash can", "obstacle" -> Kind.OBSTACLE
        "door", "puerta" -> Kind.DOOR
        "window", "ventana" -> Kind.WINDOW
        "curb", "sidewalk", "banqueta" -> Kind.CURB
        "stairs", "step", "escalera" -> Kind.STAIRS
        else -> null
    }
}
