package jsapps.qr.lector.feature.device.data

import jsapps.qr.lector.core.commands.RemoteCommandSink
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.MonotonicClock
import jsapps.qr.lector.core.session.SessionManager
import jsapps.qr.lector.feature.device.domain.DeviceReports
import jsapps.qr.lector.feature.device.domain.DeviceRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * `POST /app/latido` (§7). No se encola: si falla se descarta y el siguiente lo sustituye. Cada respuesta trae
 * `hora_servidor` (desfase del reloj) y los comandos pendientes.
 */
@Singleton
class HeartbeatSender @Inject constructor(
    private val repository: DeviceRepository,
    private val reports: DeviceReports,
    private val sessionManager: SessionManager,
    private val clockSkewMonitor: ClockSkewMonitor,
    private val commandSink: RemoteCommandSink,
    private val monotonicClock: MonotonicClock,
) {
    private val mutex = Mutex()

    @Volatile
    private var lastSentAt: Long? = null

    /** Cada `intervalo_latido_s` del servicio, y de inmediato al iniciarlo, al cambiar GPS o permisos y al volver la red. */
    suspend fun sendNow(): Boolean = send(onlyIfDue = false)

    /** Desde el trabajo periódico: no repite si el servicio ya mandó uno dentro del intervalo. */
    suspend fun sendIfDue(): Boolean = send(onlyIfDue = true)

    private suspend fun send(onlyIfDue: Boolean): Boolean = mutex.withLock {
        val session = sessionManager.currentSession() ?: return@withLock false
        val intervalMillis = session.config.heartbeatIntervalSeconds.coerceAtLeast(MIN_INTERVAL_SECONDS) * 1000L
        val last = lastSentAt
        if (onlyIfDue && last != null && monotonicClock.elapsedMillis() - last < intervalMillis) return@withLock false

        val startedAt = monotonicClock.elapsedMillis()
        when (val result = repository.sendHeartbeat(reports.heartbeat())) {
            is AppResult.Success -> {
                val finishedAt = monotonicClock.elapsedMillis()
                lastSentAt = finishedAt
                result.data.serverTime?.let { clockSkewMonitor.onServerTime(it, (startedAt + finishedAt) / 2) }
                if (result.data.commands.isNotEmpty()) commandSink.submit(result.data.commands)
                true
            }
            is AppResult.Failure -> false
        }
    }

    private companion object {
        const val MIN_INTERVAL_SECONDS = 10
    }
}
