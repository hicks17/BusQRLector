package jsapps.qr.lector.feature.trips.domain

/** Botón principal del detalle (APP-OPERADOR-NATIVA.md §4.3). */
sealed interface MainAction {
    data object Confirm : MainAction
    data object StartRoute : MainAction
    data class ArriveAtStop(val stop: TripStop) : MainAction
    data object Finish : MainAction

    /** Solo lectura: terminado, cancelado, otro estatus o desconfirmado. */
    data object None : MainAction
}

data class TripActions(
    val main: MainAction,
    /** Acceso secundario "Finalizar" con paradas pendientes; pide confirmación. */
    val canFinishEarly: Boolean,
)

object MainActionResolver {

    fun resolve(trip: Trip): TripActions {
        // La tabla manda "sin botón de acción" para un viaje desconfirmado, sin importar su estatus.
        if (trip.unconfirmed) return TripActions(MainAction.None, canFinishEarly = false)
        val nextStop = trip.nextPendingStop
        val main = when {
            trip.status == TripStatus.SCHEDULED -> MainAction.Confirm
            trip.status == TripStatus.CONFIRMED -> MainAction.StartRoute
            trip.status.isActive && nextStop != null -> MainAction.ArriveAtStop(nextStop)
            trip.status.isActive -> MainAction.Finish
            else -> MainAction.None
        }
        return TripActions(main = main, canFinishEarly = trip.status.isActive && nextStop != null)
    }
}
