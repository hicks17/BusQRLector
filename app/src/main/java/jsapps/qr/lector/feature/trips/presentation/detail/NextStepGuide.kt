package jsapps.qr.lector.feature.trips.presentation.detail

import jsapps.qr.lector.R
import jsapps.qr.lector.core.ui.UiText
import jsapps.qr.lector.feature.trips.domain.Trip
import jsapps.qr.lector.feature.trips.domain.TripCommand

/**
 * Aviso después de cada acción del viaje: qué se registró y cuál es el siguiente botón. [trip] es el viaje antes de la
 * acción. Los botones se nombran con su texto real en pantalla. Notas e incidencias no cambian el viaje: sin aviso.
 */
internal object NextStepGuide {

    fun after(command: TripCommand, trip: Trip): UiText? = when (command) {
        TripCommand.Confirm -> UiText.Resource(R.string.next_step_confirmed)
        is TripCommand.StartRoute -> trip.nextPendingStop
            ?.let { UiText.Resource(R.string.next_step_route_started, listOf(it.order)) }
            ?: UiText.Resource(R.string.next_step_route_started_no_stops)
        is TripCommand.ArriveAtStop -> {
            val arrived = trip.stops.firstOrNull { it.id == command.stopId }?.order
            val next = trip.stops.firstOrNull { !it.isRegistered && it.id != command.stopId }
            when {
                arrived == null -> null
                next != null -> UiText.Resource(R.string.next_step_arrived, listOf(arrived, next.order))
                else -> UiText.Resource(R.string.next_step_last_stop, listOf(arrived))
            }
        }
        is TripCommand.Finish -> UiText.Resource(R.string.next_step_finished)
        is TripCommand.AddNote, is TripCommand.ReportIncident -> null
    }
}
