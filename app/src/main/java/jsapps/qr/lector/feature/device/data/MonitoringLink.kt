package jsapps.qr.lector.feature.device.data

import android.util.Log
import jsapps.qr.lector.core.device.DeviceStatus
import jsapps.qr.lector.core.device.DeviceStatusReader
import jsapps.qr.lector.core.session.TrackingConfig
import jsapps.qr.lector.feature.device.data.socket.CommandSocketSupervisor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Enlace con monitoreo mientras corre el servicio de ubicación: latido cada `intervalo_latido_s` (el primero al
 * iniciar), latido inmediato si cambian el GPS o los permisos (§7) y el socket de comandos (§8).
 */
class MonitoringLink @Inject constructor(
    private val heartbeatSender: HeartbeatSender,
    private val deviceStatusReader: DeviceStatusReader,
    private val socketSupervisor: CommandSocketSupervisor,
) {
    suspend fun run(config: TrackingConfig): Unit = coroutineScope {
        launch {
            val intervalMillis = config.heartbeatIntervalSeconds.coerceAtLeast(MIN_INTERVAL_SECONDS) * 1000L
            while (isActive) {
                guarded("latido") { heartbeatSender.sendNow() }
                delay(intervalMillis)
            }
        }
        launch {
            deviceStatusReader.status
                .map(DeviceStatus::reportedKey)
                .distinctUntilChanged()
                .drop(1)
                .collect { guarded("latido por cambio de estado") { heartbeatSender.sendNow() } }
        }
        launch { guarded("socket") { socketSupervisor.run() } }
    }

    private suspend fun guarded(what: String, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Falló $what: ${e::class.simpleName}")
        }
    }

    private companion object {
        const val TAG = "MonitoringLink"
        const val MIN_INTERVAL_SECONDS = 10
    }
}

/** Lo que el latido reporta de permisos y GPS; la batería cambia sola y no amerita un latido extra. */
private fun DeviceStatus.reportedKey() = Triple(locationEnabled, backgroundLocation, hasForegroundLocation)
