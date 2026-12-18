package mx.lia.app.domain

/** Dónde está un objeto respecto al usuario (RF04). */
enum class Direction(val spoken: String) {
    LEFT("a tu izquierda"), CENTER("al frente"), RIGHT("a tu derecha")
}

/**
 * Tipos de cosas que Lía distingue. [hazard] = puede estorbar al caminar;
 * [reference] = sirve para orientarse (RF03).
 */
enum class Kind(val es: String, val hazard: Boolean, val reference: Boolean, val realHeightM: Float, val urgent: Boolean = false) {
    PERSON("Persona", true, false, 1.7f),
    VEHICLE("Vehículo", true, false, 1.5f, urgent = true),
    FURNITURE("Mueble", true, false, 0.9f),
    OBSTACLE("Obstáculo", true, false, 0.8f),
    ANIMAL("Animal", true, false, 0.6f),
    STAIRS("Escalón o escalera", true, true, 0.5f, urgent = true),
    DOOR("Puerta", false, true, 2.0f),
    WINDOW("Ventana", false, true, 1.2f),
    CURB("Banqueta", false, true, 0.2f),
    STREET_SIGN("Señal", false, true, 0.7f),
}

/** Caja normalizada (0..1) respecto a la imagen ya girada hacia arriba. */
data class BoxN(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width get() = right - left
    val height get() = bottom - top
    val centerX get() = (left + right) / 2f
}

data class Detection(
    val kind: Kind,
    val rawLabel: String,
    val score: Float,
    val box: BoxN,
    val direction: Direction,
    /** Distancia aproximada en metros. Es una estimación por tamaño, no una medición. */
    val distanceM: Float,
)

/** Un aviso que Lía va a decir. */
data class Announcement(val text: String, val urgent: Boolean, val key: String, val at: Long)
