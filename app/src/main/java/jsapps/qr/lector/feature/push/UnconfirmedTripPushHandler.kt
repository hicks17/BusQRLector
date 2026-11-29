package jsapps.qr.lector.feature.push

import jsapps.qr.lector.core.session.SessionManager
import jsapps.qr.lector.feature.push.data.UnconfirmedTripPush
import jsapps.qr.lector.feature.trips.domain.TripRepository
import jsapps.qr.lector.feature.trips.domain.TripStatus
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Push recibido con la app abierta (FCM no lo muestra en ese caso). */
class UnconfirmedTripPushHandler @Inject constructor(
    private val sessionManager: SessionManager,
    private val tripRepository: TripRepository,
    private val notifications: TripAlertNotifications,
) {
    /** @return true si se mostró el aviso. */
    suspend fun handle(push: UnconfirmedTripPush): Boolean {
        if (sessionManager.currentSession() == null) return false
        // Si ya lo confirmó sin red (la acción espera en la cola), el aviso del servidor llegó tarde: no se muestra.
        val trip = tripRepository.observeTrip(push.tripId).first()
        if (trip != null && trip.status != TripStatus.SCHEDULED) return false
        notifications.show(push)
        return true
    }
}
