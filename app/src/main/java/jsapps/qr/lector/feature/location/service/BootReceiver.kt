package jsapps.qr.lector.feature.location.service

import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import jsapps.qr.lector.core.common.ApplicationScope
import jsapps.qr.lector.core.device.DeviceStatusReader
import jsapps.qr.lector.core.device.InjectableBroadcastReceiver
import jsapps.qr.lector.core.session.SessionManager
import jsapps.qr.lector.feature.trips.domain.TripRepository
import jsapps.qr.lector.feature.trips.domain.TripSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Reanuda el viaje tras reiniciar el teléfono o actualizar la app (§6.2). BOOT_COMPLETED y MY_PACKAGE_REPLACED son
 * excepciones a la restricción de iniciar servicios en segundo plano, pero un servicio tipo `location` creado así solo
 * puede leer la ubicación con el permiso "todo el tiempo"; sin él, o si el sistema lo rechaza, se avisa con una
 * notificación que al tocarse lo inicia (ver DECISIONES.md).
 */
@AndroidEntryPoint
class BootReceiver : InjectableBroadcastReceiver() {

    @Inject lateinit var sessionManager: SessionManager
    @Inject lateinit var tripRepository: TripRepository
    @Inject lateinit var deviceStatusReader: DeviceStatusReader
    @Inject lateinit var coordinator: TrackingCoordinator
    @Inject lateinit var notifications: TrackingNotifications
    @Inject lateinit var tripSync: TripSync
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pending = goAsync()
        scope.launch {
            try {
                resume()
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun resume() {
        sessionManager.currentSession() ?: return
        tripSync.requestSync()
        val active = tripRepository.observeActiveTrips().first()
        if (active.isEmpty()) return
        val status = deviceStatusReader.refresh()
        val started = status.backgroundLocation && coordinator.ensureRunning()
        if (!started) notifications.showResume(active.first().id)
    }
}
