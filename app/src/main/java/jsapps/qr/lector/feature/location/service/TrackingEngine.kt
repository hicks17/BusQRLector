package jsapps.qr.lector.feature.location.service

import jsapps.qr.lector.core.session.TrackingConfig
import jsapps.qr.lector.feature.location.data.TrackingStatusStore
import jsapps.qr.lector.feature.location.domain.AdaptiveFrequencyPolicy
import jsapps.qr.lector.feature.location.domain.LocationRepository
import jsapps.qr.lector.feature.location.domain.LocationSource
import jsapps.qr.lector.feature.location.domain.PointFilter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

/**
 * Lectura continua del GPS durante el viaje: filtra (§6.2), encola, suma el odómetro de los viajes iniciados y ajusta la
 * frecuencia (movimiento / detenido). Corre hasta que cancelan su corrutina (el servicio se detiene).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TrackingEngine @Inject constructor(
    private val locationSource: LocationSource,
    private val locationRepository: LocationRepository,
    private val statusStore: TrackingStatusStore,
    private val batteryLevel: BatteryLevelProvider,
    private val clock: Clock,
) {

    /** Debe correr en un despachador de un solo hilo: la política la tocan el lector y el reloj. */
    suspend fun run(config: TrackingConfig, activeTripIds: StateFlow<Set<Long>>) = coroutineScope {
        val policy = AdaptiveFrequencyPolicy(config, startMillis = clock.millis())
        val request = MutableStateFlow(policy.request)

        launch {
            while (isActive) {
                delay(TICK_MILLIS)
                if (policy.onTick(clock.millis())) request.value = policy.request
            }
        }

        request
            .onEach { statusStore.modeChanged(it.mode) }
            .flatMapLatest { spec -> locationSource.updates(spec) }
            .collect { fix ->
                val point = PointFilter.accept(fix, config.maxAccuracyMeters, batteryLevel.current()) ?: return@collect
                locationRepository.record(point, activeTripIds.value)
                statusStore.fixAccepted(point.geoPoint, point.recordedAt)
                if (policy.onPoint(point)) request.value = policy.request
            }
    }

    companion object {
        const val TICK_MILLIS = 30_000L
    }
}

fun interface BatteryLevelProvider {
    fun current(): Int?
}
