package mx.lia.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.BatteryManager
import java.net.URLEncoder

object DeviceUtils {
    /** Lee el porcentaje real de batería del celular (0..100). */
    fun batteryPercent(ctx: Context): Int {
        val bm = ctx.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return 100
        val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        return if (pct in 0..100) pct else 100
    }

    /** Abre el marcador telefónico sin requerir permiso CALL_PHONE. */
    fun openDialer(ctx: Context, phone: String) {
        val clean = phone.filter { it.isDigit() || it == '+' }.ifBlank { "911" }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { ctx.startActivity(intent) }
    }

    /** Abre WhatsApp con mensaje pre-armado (enlace wa.me, cero permisos especiales). */
    fun openWhatsApp(ctx: Context, phone: String, message: String): Boolean {
        val digits = phone.filter { it.isDigit() }
        val encoded = URLEncoder.encode(message, "UTF-8")
        val url = if (digits.isNotBlank()) "https://wa.me/$digits?text=$encoded" else "https://wa.me/?text=$encoded"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { ctx.startActivity(intent); true }.getOrDefault(false)
    }

    /** Abre la app de mensajes SMS del sistema con texto pre-armado (sin permiso SEND_SMS). */
    fun openSms(ctx: Context, phone: String, message: String): Boolean {
        val clean = phone.filter { it.isDigit() || it == '+' }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("sms:$clean")).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { ctx.startActivity(intent); true }.getOrDefault(false)
    }

    /** Enlace directo de ubicación compatible con Google Maps. */
    fun mapsLocationLink(lat: Double, lng: Double): String =
        "https://maps.google.com/?q=$lat,$lng"
}
