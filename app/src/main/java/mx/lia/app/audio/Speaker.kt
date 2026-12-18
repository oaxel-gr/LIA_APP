package mx.lia.app.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** Voz de Lía (TextToSpeech del sistema, español de México) y vibración (RF05, RNF04). */
@Singleton
class Speaker @Inject constructor(@ApplicationContext private val ctx: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private val _last = MutableStateFlow("")
    val lastSpoken: StateFlow<String> = _last
    @Volatile var muted = false
    @Volatile private var mutedUntilMs = 0L
    @Volatile var vibrationEnabled = true
    @Volatile var rate = 1.05f
        set(v) { field = v; tts?.setSpeechRate(v) }

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= 31) (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        else @Suppress("DEPRECATION") ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun init() {
        if (tts != null) return
        tts = TextToSpeech(ctx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val t = tts ?: return@TextToSpeech
                val r = t.setLanguage(Locale("es", "MX"))
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) t.setLanguage(Locale("es", "ES"))
                t.setSpeechRate(rate)
                ready = true
            }
        }
    }

    fun muteFor(durationMs: Long) {
        mutedUntilMs = System.currentTimeMillis() + durationMs
        stop()
    }

    fun clearTimedMute() { mutedUntilMs = 0L }

    /** [urgent] corta lo que se esté diciendo; si no, se encola. */
    fun say(text: String, urgent: Boolean = false) {
        _last.value = text
        val tempMuted = System.currentTimeMillis() < mutedUntilMs
        if (urgent && !tempMuted) buzz(urgent = true)
        if (muted || tempMuted || !ready) return
        tts?.speak(text, if (urgent) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, "lia-${System.nanoTime()}")
    }

    fun stop() { tts?.stop() }

    fun buzz(urgent: Boolean) {
        if (!vibrationEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val pattern = if (urgent) longArrayOf(0, 120, 80, 120, 80, 220) else longArrayOf(0, 60)
        v.vibrate(VibrationEffect.createWaveform(pattern, -1))
    }

    fun shutdown() { tts?.shutdown(); tts = null; ready = false }
}
