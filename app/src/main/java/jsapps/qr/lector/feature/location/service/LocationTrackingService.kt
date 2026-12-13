package jsapps.qr.lector.feature.location.service

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import dagger.hilt.android.AndroidEntryPoint
import jsapps.qr.lector.core.session.SessionManager
import jsapps.qr.lector.feature.device.data.MonitoringLink
import jsapps.qr.lector.feature.location.data.TrackingStatusStore
import jsapps.qr.lector.feature.trips.domain.TripRepository
import jsapps.qr.lector.feature.trips.domain.TripSync
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Foreground Service tipo `location` (§6.2): corre mientras haya un viaje iniciado según el estado efectivo (cola
 * incluida). Lee el GPS con [TrackingEngine], envía acciones y puntos cada `intervalo_envio_s` y mantiene el latido y
 * el socket de comandos con [MonitoringLink].
 */
@AndroidEntryPoint
class LocationTrackingService : Service() {

    @Inject lateinit var engine: TrackingEngine
    @Inject lateinit var tripRepository: TripRepository
    @Inject lateinit var sessionManager: SessionManager
    @Inject lateinit var statusStore: TrackingStatusStore
    @Inject lateinit var notifications: TrackingNotifications
    @Inject lateinit var tripSync: TripSync
    @Inject lateinit var monitoringLink: MonitoringLink

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var trackingJob: Job? = null
    @Volatile private var lastStartId = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        // startForeground va primero: si no se llama a tiempo tras startForegroundService el sistema cierra la app.
        if (!enterForeground()) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (trackingJob?.isActive != true) trackingJob = scope.launch { track() }
        return START_STICKY
    }

    private fun enterForeground(): Boolean = try {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0
        ServiceCompat.startForeground(this, TrackingNotifications.TRACKING_NOTIFICATION_ID, notifications.tracking(null), type)
        statusStore.serviceStarted()
        notifications.cancelResume()
        true
    } catch (e: SecurityException) {
        // Android 14+: sin permiso de ubicación no se puede crear un servicio tipo location.
        Log.w(TAG, "Sin permiso para el servicio de ubicación")
        false
    } catch (e: IllegalStateException) {
        // ForegroundServiceStartNotAllowedException (Android 12+): inicio desde segundo plano no permitido.
        Log.w(TAG, "El sistema no permitió iniciar el servicio: ${e::class.simpleName}")
        false
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun track() = coroutineScope {
        val session = sessionManager.currentSession() ?: return@coroutineScope stopTracking()
        val activeTrips = tripRepository.observeActiveTrips().stateIn(this)
        if (activeTrips.value.isEmpty()) return@coroutineScope stopTracking()
        val activeTripIds = activeTrips.map { trips -> trips.map { it.id }.toSet() }.distinctUntilChanged().stateIn(this)

        launch {
            // Se detiene sola al finalizar el último viaje, si monitoreo lo cancela o al cerrar sesión (caché vacía). Con un
            // margen: si en ese lapso vuelve a haber viaje activo, collectLatest cancela el paro y no se reinicia el servicio.
            activeTrips.collectLatest { trips ->
                if (trips.isEmpty()) {
                    delay(STOP_GRACE_MS)
                    stopTracking()
                } else {
                    notifications.updateTracking(trips.first().id)
                }
            }
        }
        launch(Dispatchers.Default.limitedParallelism(1)) {
            try {
                engine.run(session.config, activeTripIds)
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                Log.w(TAG, "Se perdió el permiso de ubicación durante el viaje")
                stopTracking()
            }
        }
        // Latido, comandos y socket: solo mientras corre el servicio (§7 y §8).
        launch { monitoringLink.run(session.config) }
        launch {
            val intervalMillis = session.config.sendIntervalSeconds.coerceAtLeast(5) * 1000L
            while (isActive) {
                try {
                    tripSync.flushNow()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Envío fallido: ${e::class.simpleName}")
                }
                delay(intervalMillis)
            }
        }
    }

    private fun stopTracking() {
        trackingJob?.cancel()
        statusStore.serviceStopped()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        // Con el id: si ya se pidió otro inicio (otro viaje) y aún no llega a onStartCommand, el servicio no se destruye.
        // Destruirlo antes de su startForeground cierra la app.
        stopSelf(lastStartId)
    }

    override fun onDestroy() {
        scope.cancel()
        statusStore.serviceStopped()
        super.onDestroy()
    }

    private companion object {
        const val TAG = "LocationTracking"
        const val STOP_GRACE_MS = 2_000L
    }
}
