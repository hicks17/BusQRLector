package jsapps.qr.lector.feature.profile.domain

import jsapps.qr.lector.feature.location.domain.LocationRepository
import jsapps.qr.lector.feature.trips.domain.TripRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

/** "Hay N datos sin enviar" (§4.7): acciones del viaje (incluidas notas e incidencias) + puntos GPS. */
class ObservePendingDataCountUseCase @Inject constructor(
    private val tripRepository: TripRepository,
    private val locationRepository: LocationRepository,
) {
    operator fun invoke(): Flow<Int> = combine(
        tripRepository.observePendingActionCount(),
        locationRepository.observePendingPointCount(),
    ) { actions, points -> actions + points }.distinctUntilChanged()
}
