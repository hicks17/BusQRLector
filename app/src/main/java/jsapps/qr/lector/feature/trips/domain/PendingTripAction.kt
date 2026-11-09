package jsapps.qr.lector.feature.trips.domain

import java.time.Instant

/** Acción en la cola local (`pending_actions`). */
data class PendingTripAction(
    val id: Long,
    val tripId: Long,
    val kind: Kind,
    val stopId: Long?,
    val passengers: Int?,
    val km: Double?,
    val eventAt: Instant,
    val state: State,
    val attempts: Int,
    /** `message` del servidor cuando la rechazó. */
    val errorMessage: String?,
    /** `codigo` del servidor o [EXPIRED_CODE]. */
    val errorCode: String?,
) {
    enum class Kind {
        CONFIRM, START_ROUTE, ARRIVE_STOP, FINISH,

        /** No cambian el estatus; se aceptan en cualquier estatus y no son idempotentes (§5.4). */
        NOTE, INCIDENT;

        val changesStatus: Boolean get() = this != NOTE && this != INCIDENT
    }

    /** PENDING: se reintenta hasta que el servidor responda. REJECTED: ya no se envía; se avisa al operador. */
    enum class State { PENDING, REJECTED }

    companion object {
        /** Más de 7 días sin poder enviarse (APP-OPERADOR-NATIVA.md §9). */
        const val EXPIRED_CODE = "EXPIRADA"
    }
}
