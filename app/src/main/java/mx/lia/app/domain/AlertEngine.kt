package mx.lia.app.domain

/**
 * Decide qué decir y cuándo (RF05, RF06, RNF04, RNF05).
 *  - Exige ver el objeto en [minFrames] cuadros seguidos antes de avisar (evita falsos avisos).
 *  - No repite el mismo aviso hasta pasado un tiempo, salvo que se acerque mucho.
 *  - Dice una sola cosa a la vez, la más importante.
 * No usa Android: se prueba con pruebas unitarias normales.
 */
class AlertEngine(
    private val minFrames: Int = 2,
    private var minScore: Float = 0.5f,
    private val cooldownMs: Long = 4_000,
    private val urgentCooldownMs: Long = 2_000,
    private val minGapMs: Long = 1_200,
    private var urgentDistanceM: Float = 1.5f,
    private val hazardRangeM: Float = 4f,
    private val sideRangeM: Float = 3f,
    private val referenceRangeM: Float = 5f,
) {
    private class Track(var frames: Int = 0, var lastSeenFrame: Long = 0, var lastSpokenAt: Long = -1, var lastDistance: Float = 99f)

    private val tracks = HashMap<String, Track>()
    private var frameNo = 0L
    private var lastAnnouncementAt = -1_000_000L

    fun configure(minScore: Float, urgentDistanceM: Float) {
        this.minScore = minScore.coerceIn(0.25f, 0.9f)
        this.urgentDistanceM = urgentDistanceM.coerceIn(0.8f, 3.5f)
    }

    fun reset() { tracks.clear(); frameNo = 0; lastAnnouncementAt = -1_000_000L }

    fun process(detections: List<Detection>, nowMs: Long): Announcement? {
        frameNo++
        val seenKeys = HashSet<String>()
        var best: Candidate? = null

        for (d in detections) {
            if (d.score < minScore) continue
            val key = "${d.kind}:${d.direction}"
            // Si hay dos del mismo tipo y lado, nos quedamos con la más cercana.
            if (!seenKeys.add(key)) continue
            val t = tracks.getOrPut(key) { Track() }
            t.frames = if (t.lastSeenFrame == frameNo - 1 || t.frames == 0) t.frames + 1 else 1
            t.lastSeenFrame = frameNo
            if (t.frames < minFrames) continue

            val priority = priority(d) ?: continue
            val urgent = d.kind.urgent && d.distanceM <= urgentDistanceM + 1f || (d.kind.hazard && d.direction == Direction.CENTER && d.distanceM <= urgentDistanceM)
            val cd = if (urgent) urgentCooldownMs else cooldownMs
            val closer = d.distanceM <= t.lastDistance - 1.5f
            val due = t.lastSpokenAt < 0 || nowMs - t.lastSpokenAt >= cd || (closer && nowMs - t.lastSpokenAt >= 1_000)
            if (!due) continue
            val c = Candidate(d, key, t, priority + if (urgent) 100 else 0, urgent)
            if (best == null || c.score > best.score) best = c
        }
        // Olvidar rastros que ya no se ven.
        tracks.entries.removeAll { frameNo - it.value.lastSeenFrame > 6 }

        val c = best ?: return null
        if (!c.urgent && nowMs - lastAnnouncementAt < minGapMs) return null
        c.track.lastSpokenAt = nowMs
        c.track.lastDistance = c.d.distanceM
        lastAnnouncementAt = nowMs
        return Announcement(phrase(c.d, c.urgent), c.urgent, c.key, nowMs)
    }

    private class Candidate(val d: Detection, val key: String, val track: Track, val score: Int, val urgent: Boolean)

    /** Mayor número = más importante. Null = no vale la pena avisar. */
    private fun priority(d: Detection): Int? {
        val dist = d.distanceM
        return when {
            d.kind.hazard && d.direction == Direction.CENTER && dist <= hazardRangeM -> 60 - dist.toInt()
            d.kind.hazard && d.direction != Direction.CENTER && dist <= sideRangeM -> 40 - dist.toInt()
            d.kind.reference && dist <= referenceRangeM -> 20 - dist.toInt()
            else -> null
        }
    }

    companion object {
        fun metersToWords(m: Float): String = when {
            m <= 0.75f -> "a medio metro"
            m <= 1.25f -> "a un metro"
            m <= 1.75f -> "a metro y medio"
            m <= 2.25f -> "a dos metros"
            else -> "a ${Math.round(m)} metros"
        }

        fun phrase(d: Detection, urgent: Boolean): String {
            val what = d.kind.es
            val where = d.direction.spoken
            return when {
                urgent && d.direction == Direction.CENTER -> "¡Cuidado! $what al frente, ${metersToWords(d.distanceM)}"
                urgent -> "¡Cuidado! $what $where"
                d.kind.hazard && d.direction == Direction.CENTER -> "$what al frente, ${metersToWords(d.distanceM)}"
                else -> "$what $where"
            }
        }
    }
}
