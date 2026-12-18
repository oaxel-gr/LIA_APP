package mx.lia.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class ValidationResult(val ok: Boolean, val title: String, val detail: String)

/** Validadores reales de red para probar claves directamente desde la app. */
object ApiValidators {
    suspend fun validateMapsApiKey(rawKey: String): ValidationResult = withContext(Dispatchers.IO) {
        val key = rawKey.trim()
        if (key.isBlank()) {
            return@withContext ValidationResult(false, "Clave vacía", "Escribe tu Google Maps API Key antes de validar.")
        }
        if (key.length < 20) {
            return@withContext ValidationResult(false, "Formato incompleto", "Las claves de Google Maps suelen tener alrededor de 39 caracteres (empiezan con AIza…).")
        }
        runCatching {
            val url = "https://maps.googleapis.com/maps/api/directions/json" +
                "?origin=20.5888,-100.3899" +
                "&destination=${URLEncoder.encode("Alameda Hidalgo, Querétaro", "UTF-8")}" +
                "&mode=walking&language=es&key=${URLEncoder.encode(key, "UTF-8")}"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = JSONObject(body)
            val status = json.optString("status", "UNKNOWN")
            val msg = json.optString("error_message", "")
            when (status) {
                "OK" -> ValidationResult(
                    ok = true,
                    title = "Clave válida y funcionando",
                    detail = "Directions API respondió correctamente. Ya puedes calcular rutas a pie y recibir guía por voz.",
                )
                "REQUEST_DENIED" -> ValidationResult(
                    ok = false,
                    title = "Permiso denegado",
                    detail = msg.ifBlank { "Verifica que Directions API y facturación estén habilitadas en Google Cloud Console." },
                )
                "OVER_QUERY_LIMIT", "OVER_DAILY_LIMIT" -> ValidationResult(
                    ok = false,
                    title = "Límite excedido",
                    detail = msg.ifBlank { "Tu clave alcanzó el límite de cuota o falta activar la facturación." },
                )
                "INVALID_REQUEST" -> ValidationResult(
                    ok = false,
                    title = "Solicitud rechazada",
                    detail = msg.ifBlank { "Google rechazó la prueba ($status)." },
                )
                else -> ValidationResult(
                    ok = false,
                    title = "Respuesta: $status",
                    detail = msg.ifBlank { "No se pudo confirmar la validez de la clave." },
                )
            }
        }.getOrElse { e ->
            ValidationResult(
                ok = false,
                title = "Sin conexión",
                detail = "No pude contactar a Google Maps: ${e.message ?: "revisa tu internet"}.",
            )
        }
    }

    suspend fun validateSupabase(rawUrl: String, rawKey: String): ValidationResult = withContext(Dispatchers.IO) {
        val base = rawUrl.trim().trimEnd('/')
        val key = rawKey.trim()
        if (!base.startsWith("https://") && !base.startsWith("http://")) {
            return@withContext ValidationResult(false, "URL inválida", "Debe empezar con https:// (ejemplo: https://tu-proyecto.supabase.co).")
        }
        if (key.length < 15) {
            return@withContext ValidationResult(false, "Anon Key incompleta", "Copia la clave anon/public desde Project Settings → API en Supabase.")
        }
        runCatching {
            val conn = (URL("$base/rest/v1/object_catalog?select=kind&limit=1").openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
                setRequestProperty("apikey", key)
                setRequestProperty("Authorization", "Bearer $key")
            }
            val code = conn.responseCode
            when (code) {
                in 200..299 -> ValidationResult(
                    ok = true,
                    title = "Supabase conectado",
                    detail = "La tabla object_catalog respondió correctamente (HTTP $code). Listo para sincronizar.",
                )
                404 -> ValidationResult(
                    ok = false,
                    title = "Falta correr el SQL",
                    detail = "Supabase respondió HTTP 404. Ejecuta backend/001_esquema_y_semilla.sql en el SQL Editor.",
                )
                401, 403 -> ValidationResult(
                    ok = false,
                    title = "Acceso rechazado (HTTP $code)",
                    detail = "Revisa que la Anon Key sea la correcta y que las políticas RLS permitan leer object_catalog.",
                )
                else -> ValidationResult(
                    ok = false,
                    title = "Respuesta HTTP $code",
                    detail = "Verifica la URL del proyecto en Supabase.",
                )
            }
        }.getOrElse { e ->
            ValidationResult(
                ok = false,
                title = "Error de conexión",
                detail = e.message ?: "No se pudo conectar con Supabase.",
            )
        }
    }
}
