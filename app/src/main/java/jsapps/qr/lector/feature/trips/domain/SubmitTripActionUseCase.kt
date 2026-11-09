package jsapps.qr.lector.feature.trips.domain

import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.onSuccess
import java.time.Instant
import javax.inject.Inject

/**
 * La acción queda en la cola (la UI ya la ve aplicada) y se pide el envío. El servicio de ubicación se enciende o apaga
 * solo, porque `TrackingCoordinator` observa el estado efectivo.
 */
class SubmitTripActionUseCase @Inject constructor(
    private val tripRepository: TripRepository,
    private val tripSync: TripSync,
) {
    suspend operator fun invoke(tripId: Long, command: TripCommand, eventAt: Instant): AppResult<Unit> =
        tripRepository.submit(tripId, command, eventAt).onSuccess { tripSync.requestSync() }
}
