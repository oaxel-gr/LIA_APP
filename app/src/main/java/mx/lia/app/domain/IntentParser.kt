package mx.lia.app.domain

import java.text.Normalizer

/** Lo que le pides a Lía por voz o texto. Reglas simples en español; sin internet. */
sealed interface LiaIntent {
    data class NavigateTo(val destination: String) : LiaIntent
    data object WhatsAhead : LiaIntent
    data class SavePlace(val name: String?) : LiaIntent
    data object StopNavigation : LiaIntent
    data object Repeat : LiaIntent
    data object ShareLocation : LiaIntent
    data object StopSharing : LiaIntent
    data object Sos : LiaIntent
    data object Where : LiaIntent
    data object Mute : LiaIntent
    data object Unmute : LiaIntent
    data class Unknown(val text: String) : LiaIntent
}

object IntentParser {
    fun normalize(s: String): String =
        Normalizer.normalize(s.lowercase().trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").replace(Regex("[¿?¡!.,;:«»\"]"), " ").replace(Regex("\\s+"), " ").trim()

    fun parse(raw: String): LiaIntent {
        val t = normalize(raw)
        if (t.isEmpty()) return LiaIntent.Unknown(raw)
        fun has(vararg w: String) = w.any { t.contains(it) }

        if (has("ayuda", "auxilio", "emergencia", "sos")) return LiaIntent.Sos
        if (has("deja de compartir", "no compartas", "deja de mandar mi ubicacion")) return LiaIntent.StopSharing
        if (has("comparte mi ubicacion", "comparte ubicacion", "manda mi ubicacion")) return LiaIntent.ShareLocation
        if (has("cancela la ruta", "termina la ruta", "terminar ruta", "deja de guiarme", "detener ruta", "cancela ruta")) return LiaIntent.StopNavigation
        if (has("repite", "repitelo", "otra vez", "que dijiste")) return LiaIntent.Repeat
        if (has("silencio", "callate", "silencia")) return LiaIntent.Mute
        if (has("activa la voz", "habla de nuevo", "quita el silencio")) return LiaIntent.Unmute
        if (has("que hay", "que tengo", "que ves", "frente a mi", "adelante", "alrededor")) return LiaIntent.WhatsAhead
        if (has("donde estoy", "mi ubicacion", "en que calle")) return LiaIntent.Where

        Regex("^(guarda|guardar|recuerda|marca)( este)?( lugar| sitio| punto)?( como| con el nombre de)? ?(.*)$").find(t)?.let { m ->
            if (t.startsWith("guarda") || t.startsWith("guardar") || t.startsWith("recuerda") || t.startsWith("marca")) {
                val name = m.groupValues[5].trim().ifBlank { null }
                return LiaIntent.SavePlace(name)
            }
        }
        Regex("^(llevame|llevarme|guiame|quiero ir|vamos|ve|ir|navega|ruta|como llego|como llegar)( a| al| a la| hasta| hacia)? ?(.*)$").find(t)?.let { m ->
            val dest = m.groupValues[3].trim()
            if (dest.isNotEmpty()) return LiaIntent.NavigateTo(dest)
        }
        return LiaIntent.Unknown(raw)
    }
}
