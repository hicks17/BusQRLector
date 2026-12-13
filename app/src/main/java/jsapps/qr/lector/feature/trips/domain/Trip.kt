package jsapps.qr.lector.feature.trips.domain

import jsapps.qr.lector.core.common.GeoPoint
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

data class Trip(
    val id: Long,
    val date: LocalDate,
    val status: TripStatus,
    /**
     * `estatus_nombre` del servidor. null cuando el estatus cambió en el celular (acción en cola o recién enviada)
     * y el servidor todavía no confirma el nombre: la UI usa su propio texto para [status].
     */
    val statusName: String?,
    /** `desconfirmado`: monitoreo lo desconfirmó; la app no debe ofrecer Confirmar. */
    val unconfirmed: Boolean,
    val routeId: Long?,
    val routeName: String?,
    val clientName: String?,
    val type: String?,
    val unitId: Long?,
    val unitName: String?,
    val plates: String?,
    val scheduledStart: ZonedDateTime?,
    val scheduledEnd: ZonedDateTime?,
    val confirmedAt: ZonedDateTime?,
    /** `hora_banderazo`: inicio de recorrido. */
    val routeStartedAt: ZonedDateTime?,
    /** `hora_inicio`: primera llegada a parada. */
    val startedAt: ZonedDateTime?,
    val finishedAt: ZonedDateTime?,
    val reportedPassengers: Int?,
    val traveledKm: Double?,
    val plannedKm: Double?,
    val plannedDurationMinutes: Int?,
    val route: List<GeoPoint>,
    /** Ordenadas por `orden`. */
    val stops: List<TripStop>,
    /** Cuándo llegó este estado del servidor. */
    val fetchedAt: Instant,
    /** Acciones del operador guardadas en el celular que el servidor todavía no recibe. */
    val pendingActions: Int = 0,
    /** Acciones que el servidor rechazó y el operador todavía no ha visto. */
    val rejectedActions: Int = 0,
) {
    val registeredStops: Int get() = stops.count { it.isRegistered }

    val nextPendingStop: TripStop? get() = stops.firstOrNull { !it.isRegistered }
}

data class TripStop(
    val id: Long,
    val order: Int,
    val name: String?,
    val reference: String?,
    val location: GeoPoint,
    val estimatedTime: LocalTime?,
    val arrivedAt: ZonedDateTime?,
) {
    val isRegistered: Boolean get() = arrivedAt != null
}
