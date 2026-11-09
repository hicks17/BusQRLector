package jsapps.qr.lector.feature.location.service

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import jsapps.qr.lector.core.common.ApplicationScope
import jsapps.qr.lector.core.device.DeviceStatusReader
import jsapps.qr.lector.feature.trips.domain.TripRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Enciende el servicio cuando hay algún viaje iniciado y lo apaga cuando no queda ninguno (§6.1). La decisión usa el estado
 * efectivo, así que "Iniciar recorrido" y "Finalizar" sin red también lo encienden y apagan. Si el sistema no deja iniciar
 * en segundo plano, se reintenta al volver la app a primer plano.
 */
@Singleton
class TrackingCoordinator @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val tripRepository: TripRepository,
    private val deviceStatusReader: DeviceStatusReader,
    @param:ApplicationScope private val scope: CoroutineScope,
) {
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            tripRepository.observeActiveTrips()
                .map { it.isNotEmpty() }
                .distinctUntilChanged()
                .collect { active -> if (active) ensureRunning() else stop() }
        }
    }

    fun onAppForeground() {
        scope.launch {
            if (tripRepository.observeActiveTrips().first().isNotEmpty()) ensureRunning()
        }
    }

    /** @return false si falta permiso de ubicación o el sistema no permitió iniciarlo (lo muestra el indicador). */
    fun ensureRunning(): Boolean {
        // Sin permiso, startForeground lanzaría SecurityException (Android 14+): nunca se inicia sin él.
        if (!deviceStatusReader.refresh().hasForegroundLocation) return false
        return try {
            ContextCompat.startForegroundService(context, Intent(context, LocationTrackingService::class.java))
            true
        } catch (e: IllegalStateException) {
            Log.w(TAG, "No se pudo iniciar el servicio: ${e::class.simpleName}")
            false
        } catch (e: SecurityException) {
            Log.w(TAG, "No se pudo iniciar el servicio: sin permiso")
            false
        }
    }

    fun stop() {
        context.stopService(Intent(context, LocationTrackingService::class.java))
    }

    private companion object {
        const val TAG = "TrackingCoordinator"
    }
}
