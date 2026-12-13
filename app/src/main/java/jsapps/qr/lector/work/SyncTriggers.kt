package jsapps.qr.lector.work

import jsapps.qr.lector.core.device.NetworkMonitor
import jsapps.qr.lector.core.session.SessionManager
import jsapps.qr.lector.core.common.ApplicationScope
import jsapps.qr.lector.feature.device.data.HeartbeatSender
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * "Al volver la red: vaciar acciones, luego puntos, luego enviar latido y consultar comandos" (§9). El callback también
 * llega al arrancar si ya hay red.
 */
@Singleton
class SyncTriggers @Inject constructor(
    private val networkMonitor: NetworkMonitor,
    private val scheduler: SyncScheduler,
    private val sessionManager: SessionManager,
    private val heartbeatSender: HeartbeatSender,
    @param:ApplicationScope private val scope: CoroutineScope,
) {
    private var started = false

    fun start() {
        if (started) return
        started = true
        networkMonitor.addOnAvailableListener {
            scope.launch {
                scheduler.flushNow()
                // Su respuesta trae los comandos pendientes: hace las veces de "consultar comandos".
                heartbeatSender.sendNow()
            }
        }
        networkMonitor.start()
        scope.launch {
            if (sessionManager.currentSession() != null) scheduler.ensurePeriodic()
        }
    }
}
