package jsapps.qr.lector.feature.trips.presentation.detail

import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.core.common.GeoPoint
import jsapps.qr.lector.core.ui.UiText
import jsapps.qr.lector.feature.trips.domain.MainActionResolver
import jsapps.qr.lector.feature.trips.domain.PendingTripAction
import jsapps.qr.lector.feature.trips.domain.Trip
import jsapps.qr.lector.feature.trips.domain.TripActions
import jsapps.qr.lector.feature.trips.domain.TripStatus
import jsapps.qr.lector.feature.trips.domain.TripSummary
import java.time.LocalDate

data class ServiceDetailScreenState(
    val today: LocalDate,
    /** Estado efectivo: servidor + acciones en cola. */
    val trip: Trip? = null,
    /** Room ya respondió (con o sin viaje). */
    val isLoaded: Boolean = false,
    /** Acciones que el servidor rechazó (409/403/404/400) y el operador no ha descartado. */
    val rejectedActions: List<PendingTripAction> = emptyList(),

    // Pasajeros a bordo: función heredada sin endpoint, sigue con sus datos de prueba.
    val boardedPassengers: Int = 0,

    val finishForm: FinishFormState? = null,
    /** Km medidos por GPS desde Iniciar recorrido (odómetro local). */
    val gpsKm: Double? = null,
    /** Última posición aceptada por el servicio, o una lectura al abrir el detalle. */
    val currentPosition: GeoPoint? = null,
    /** Inició el recorrido sin permiso de ubicación: la UI abre el asistente (la acción ya quedó en la cola). */
    val openPermissionsRequested: Boolean = false,

    /** Leyendo la ubicación antes de encolar (máx. 5 s) y una pausa corta después: el botón no acepta otro toque. */
    val isSubmitting: Boolean = false,
    val showEarlyFinishWarning: Boolean = false,
    val actionError: UiText? = null,
    val isRefreshing: Boolean = false,
    val refreshError: DataError? = null,
    val actionLoadingMessage: UiText? = null,
) {
    /** El viaje ya no viene del servidor (reasignado, cancelado e inactivo) y no queda en caché. */
    val notFound: Boolean get() = isLoaded && trip == null && !isRefreshing

    val tripActions: TripActions? get() = trip?.let(MainActionResolver::resolve)

    val summary: TripSummary? get() = trip?.takeIf { it.status == TripStatus.FINISHED }?.let { TripSummary.of(it, gpsKm) }

    val showPassengers: Boolean get() = trip?.status?.isActive == true
}
