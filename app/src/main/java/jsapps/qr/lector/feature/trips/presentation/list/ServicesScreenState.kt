package jsapps.qr.lector.feature.trips.presentation.list

import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.feature.trips.domain.Trip
import jsapps.qr.lector.feature.trips.domain.TripDateRange
import java.time.Instant
import java.time.LocalDate

data class ServicesScreenState(
    val today: LocalDate,
    val selectedDate: LocalDate,
    val trips: List<Trip> = emptyList(),
    /** Última descarga correcta de [selectedDate]; null = no hay caché de esa fecha. */
    val fetchedAt: Instant? = null,
    /** Room ya respondió para [selectedDate] (aunque no haya caché). */
    val isDayLoaded: Boolean = false,

    val isRefreshing: Boolean = false,
    val refreshError: DataError? = null,
    val showDatePicker: Boolean = false,
) {
    val dateRange: TripDateRange get() = TripDateRange(today)

    val isToday: Boolean get() = selectedDate == today

    val isTomorrow: Boolean get() = selectedDate == dateRange.tomorrow

    private val hasCache: Boolean get() = fetchedAt != null

    val isInitialLoading: Boolean get() = !hasCache && (isRefreshing || !isDayLoaded)

    /** Sin caché y sin poder descargar: pantalla de error con Reintentar. */
    val blockingError: DataError? get() = refreshError?.takeIf { !hasCache && !isRefreshing }

    val isEmpty: Boolean get() = hasCache && trips.isEmpty()

    /** Hay caché pero la última actualización falló: "Sin conexión — datos de HH:MM". */
    val staleSince: Instant? get() = fetchedAt?.takeIf { refreshError != null && !isRefreshing }
}
