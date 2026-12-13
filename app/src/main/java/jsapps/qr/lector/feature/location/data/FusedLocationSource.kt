package jsapps.qr.lector.feature.location.data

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
import jsapps.qr.lector.feature.location.domain.LocationRequestSpec
import jsapps.qr.lector.feature.location.domain.LocationSource
import jsapps.qr.lector.feature.location.domain.RawFix
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FusedLocationSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : LocationSource {

    private val client by lazy { LocationServices.getFusedLocationProviderClient(context) }

    /** Lo llama el servicio en primer plano, que solo arranca con el permiso concedido (TrackingCoordinator). */
    @SuppressLint("MissingPermission")
    override fun updates(spec: LocationRequestSpec): Flow<RawFix> = callbackFlow {
        val request = LocationRequest.Builder(
            if (spec.highAccuracy) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            spec.intervalMillis,
        )
            .setMinUpdateIntervalMillis(spec.intervalMillis / 2)
            .setMinUpdateDistanceMeters(spec.minDistanceMeters)
            .setWaitForAccurateLocation(false)
            .build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.locations.forEach { trySend(it.toRawFix()) }
            }
        }
        client.requestLocationUpdates(request, callback, Looper.getMainLooper()).await()
        awaitClose { client.removeLocationUpdates(callback) }
    }

    private fun Location.toRawFix() = RawFix(
        lat = latitude,
        lng = longitude,
        accuracyMeters = if (hasAccuracy()) accuracy else null,
        speedMetersPerSecond = if (hasSpeed()) speed else null,
        bearingDegrees = if (hasBearing()) bearing else null,
        timeMillis = time,
    )
}
