package jsapps.qr.lector.core.helpers

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import jsapps.qr.lector.core.common.GeoPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationHelper @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val fusedLocationClient: FusedLocationProviderClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(timeoutMillis: Long = CURRENT_TIMEOUT_MS): Location? {
        if (!hasLocationPermission()) return null
        return try {
            withTimeoutOrNull(timeoutMillis) {
                val cancellation = CancellationTokenSource()
                try {
                    fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellation.token).await()
                } finally {
                    cancellation.cancel()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Ubicación para sellar una acción del viaje sin hacer esperar al operador: la última conocida si es reciente, si no
     * una lectura nueva con tope de [timeoutMillis]. null sin permiso o sin señal (el servidor acepta lat/lng ausentes).
     */
    @SuppressLint("MissingPermission")
    suspend fun getEventLocation(
        maxAgeMillis: Long = EVENT_MAX_AGE_MS,
        timeoutMillis: Long = EVENT_TIMEOUT_MS,
    ): GeoPoint? {
        if (!hasLocationPermission()) return null
        val location = getLastKnownLocation()?.takeIf { it.ageMillis() <= maxAgeMillis } ?: getCurrentLocation(timeoutMillis)
        return location?.takeIf { it.latitude != 0.0 || it.longitude != 0.0 }?.let { GeoPoint(it.latitude, it.longitude) }
    }

    /** La última ubicación que tenga el sistema, de cualquier antigüedad; null sin permiso o si no hay ninguna. */
    @SuppressLint("MissingPermission")
    suspend fun getLastKnownLocation(): Location? {
        if (!hasLocationPermission()) return null
        return try {
            fusedLocationClient.lastLocation.await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private fun Location.ageMillis(): Long =
        TimeUnit.NANOSECONDS.toMillis(SystemClock.elapsedRealtimeNanos() - elapsedRealtimeNanos)

    private companion object {
        const val CURRENT_TIMEOUT_MS = 10_000L
        const val EVENT_TIMEOUT_MS = 5_000L
        val EVENT_MAX_AGE_MS: Long = TimeUnit.MINUTES.toMillis(2)
    }
}
