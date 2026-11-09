package jsapps.qr.lector.feature.device.data

import jsapps.qr.lector.feature.device.domain.LocationSharingPolicy
import jsapps.qr.lector.feature.trips.domain.TripRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Mismo criterio que enciende el servicio de ubicación: algún viaje iniciado según el estado efectivo. */
class ActiveTripLocationSharing @Inject constructor(
    private val tripRepository: TripRepository,
) : LocationSharingPolicy {
    override suspend fun canShareLocation(): Boolean = tripRepository.observeActiveTrips().first().isNotEmpty()
}
