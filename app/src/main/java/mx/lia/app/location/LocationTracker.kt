package mx.lia.app.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Looper
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationTracker @Inject constructor(@ApplicationContext private val ctx: Context) {
    private val client = LocationServices.getFusedLocationProviderClient(ctx)

    /** Ubicación continua. Requiere permiso de ubicación ya concedido. */
    @SuppressLint("MissingPermission")
    fun updates(intervalMs: Long = 2_000): Flow<Location> = callbackFlow {
        val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs).setMinUpdateIntervalMillis(1_000).build()
        val cb = object : LocationCallback() {
            override fun onLocationResult(r: LocationResult) { r.lastLocation?.let { trySend(it) } }
        }
        client.requestLocationUpdates(req, cb, Looper.getMainLooper())
        awaitClose { client.removeLocationUpdates(cb) }
    }

    @SuppressLint("MissingPermission")
    fun lastKnown(onResult: (Location?) -> Unit) { client.lastLocation.addOnSuccessListener(onResult).addOnFailureListener { onResult(null) } }
}
