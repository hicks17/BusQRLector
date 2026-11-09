package jsapps.qr.lector.feature.trips.domain

import jsapps.qr.lector.core.common.ServerTime

/**
 * Estado efectivo del viaje = lo que dijo el servidor + las acciones en cola, en orden. Cada acción solo se aplica si el
 * servidor la aceptaría desde el estado que lleva hasta ese punto (misma máquina de estatus); si no, se ignora y el
 * rechazo llegará al enviarla.
 */
object TripOverlay {

    fun apply(trip: Trip, actions: List<PendingTripAction>): Trip {
        val own = actions.filter { it.tripId == trip.id }
        val pending = own.filter { it.state == PendingTripAction.State.PENDING }.sortedBy { it.id }
        return pending.fold(trip) { current, action -> current.step(action) }.copy(
            pendingActions = pending.size,
            rejectedActions = own.count { it.state == PendingTripAction.State.REJECTED },
        )
    }

    private fun Trip.step(action: PendingTripAction): Trip {
        val at = action.eventAt.atZone(ServerTime.ZONE)
        return when (action.kind) {
            PendingTripAction.Kind.CONFIRM ->
                if (status == TripStatus.SCHEDULED && !unconfirmed) {
                    copy(status = TripStatus.CONFIRMED, statusName = null, confirmedAt = confirmedAt ?: at)
                } else this

            PendingTripAction.Kind.START_ROUTE ->
                if (status == TripStatus.CONFIRMED) {
                    copy(status = TripStatus.TO_START, statusName = null, routeStartedAt = routeStartedAt ?: at)
                } else this

            PendingTripAction.Kind.ARRIVE_STOP -> {
                val stop = stops.firstOrNull { it.id == action.stopId }
                if (!status.isActive || stop == null) {
                    this
                } else {
                    val withArrival = copy(
                        stops = stops.map { if (it.id == stop.id && it.arrivedAt == null) it.copy(arrivedAt = at) else it }
                    )
                    // La primera llegada pasa el viaje de en_traslado a en_curso.
                    if (status == TripStatus.TO_START) {
                        withArrival.copy(status = TripStatus.IN_PROGRESS, statusName = null, startedAt = startedAt ?: at)
                    } else withArrival
                }
            }

            PendingTripAction.Kind.FINISH ->
                if (status.isActive) {
                    copy(
                        status = TripStatus.FINISHED,
                        statusName = null,
                        finishedAt = finishedAt ?: at,
                        reportedPassengers = action.passengers ?: reportedPassengers,
                        traveledKm = action.km ?: traveledKm,
                    )
                } else this

            PendingTripAction.Kind.NOTE, PendingTripAction.Kind.INCIDENT -> this
        }
    }
}
