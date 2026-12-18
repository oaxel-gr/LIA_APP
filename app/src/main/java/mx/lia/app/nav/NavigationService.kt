package mx.lia.app.nav

import android.location.Location
import androidx.core.text.HtmlCompat
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.PolyUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mx.lia.app.BuildConfig
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class RouteStep(val instruction: String, val distanceM: Int, val end: LatLng)
data class WalkRoute(val destination: String, val points: List<LatLng>, val steps: List<RouteStep>, val distanceM: Int, val durationS: Int)

/** Ruta a pie con la API Directions de Google. Usa la clave guardada en la app o en Secrets (.env). */
object NavigationService {
    suspend fun walkingRoute(from: LatLng, destination: String, apiKeyOverride: String = ""): Result<WalkRoute> = withContext(Dispatchers.IO) {
        runCatching {
            val key = apiKeyOverride.trim().ifBlank { BuildConfig.MAPS_API_KEY.trim() }
            require(key.isNotBlank() && key != "your_google_maps_api_key_here") {
                "Falta configurar Google Maps API Key. Ábrela en Perfil → Claves e integraciones."
            }
            val url = "https://maps.googleapis.com/maps/api/directions/json?origin=${from.latitude},${from.longitude}" +
                "&destination=${URLEncoder.encode(destination, "UTF-8")}&mode=walking&language=es&region=mx&key=${URLEncoder.encode(key, "UTF-8")}"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 8000; readTimeout = 8000 }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val status = json.optString("status")
            if (status != "OK") error(
                when (status) {
                    "ZERO_RESULTS", "NOT_FOUND" -> "No encontré «$destination»"
                    "REQUEST_DENIED" -> "La llave de Google no tiene permiso para Directions API"
                    else -> "Google respondió $status"
                }
            )
            val route = json.getJSONArray("routes").getJSONObject(0)
            val leg = route.getJSONArray("legs").getJSONObject(0)
            val steps = leg.getJSONArray("steps").let { arr ->
                (0 until arr.length()).map { i ->
                    val s = arr.getJSONObject(i)
                    val end = s.getJSONObject("end_location")
                    RouteStep(
                        HtmlCompat.fromHtml(s.getString("html_instructions"), HtmlCompat.FROM_HTML_MODE_LEGACY).toString().replace("\n", ". "),
                        s.getJSONObject("distance").getInt("value"),
                        LatLng(end.getDouble("lat"), end.getDouble("lng")),
                    )
                }
            }
            WalkRoute(
                leg.optString("end_address", destination),
                PolyUtil.decode(route.getJSONObject("overview_polyline").getString("points")),
                steps,
                leg.getJSONObject("distance").getInt("value"),
                leg.getJSONObject("duration").getInt("value"),
            )
        }
    }

    fun distance(a: LatLng, b: LatLng): Float {
        val r = FloatArray(1)
        Location.distanceBetween(a.latitude, a.longitude, b.latitude, b.longitude, r)
        return r[0]
    }
}
