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
    /** Etiquetas COCO, ML Kit (on-device) y de un modelo propio con puertas, ventanas y banquetas. */
    fun map(label: String): Kind? = when (label.trim().lowercase()) {
        "person", "human", "man", "woman", "boy", "girl", "crowd", "pedestrian", "face", "selfie", "persona" -> Kind.PERSON
        "car", "bus", "truck", "motorcycle", "bicycle", "train", "vehicle", "van", "wheel", "tire", "taxi", "auto", "vehículo", "vehiculo", "bicicleta" -> Kind.VEHICLE
        "chair", "couch", "sofa", "bed", "dining table", "table", "desk", "bench", "tv", "television", "refrigerator",
        "potted plant", "plant", "toilet", "sink", "suitcase", "furniture", "cabinet", "shelf", "room", "indoor",
        "home good", "lamp", "mirror", "vase", "mueble", "silla", "mesa", "sillón", "cama" -> Kind.FURNITURE
        "dog", "cat", "horse", "bird", "pet", "animal", "puppy", "kitten", "perro", "gato" -> Kind.ANIMAL
        "traffic light", "stop sign", "fire hydrant", "parking meter", "sign", "street sign", "poster", "señal" -> Kind.STREET_SIGN
        "pole", "bollard", "trash can", "obstacle", "box", "backpack", "bag", "luggage", "bottle", "cup",
        "fashion good", "food", "umbrella", "shoe", "book", "computer", "laptop", "phone", "wall", "fence",
        "barrier", "cone", "tree", "rock", "branch", "obstáculo", "obstaculo" -> Kind.OBSTACLE
        "door", "doorway", "entrance", "gate", "puerta" -> Kind.DOOR
        "window", "glass", "ventana" -> Kind.WINDOW
        "curb", "sidewalk", "pavement", "walkway", "footpath", "crosswalk", "banqueta", "acera" -> Kind.CURB
        "stairs", "staircase", "step", "steps", "escalator", "escalera", "escalón", "escalon" -> Kind.STAIRS
        else -> null
    }
}
