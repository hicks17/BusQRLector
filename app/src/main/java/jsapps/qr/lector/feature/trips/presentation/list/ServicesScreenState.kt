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

    /** Hay una descarga en curso, la pidiera el operador o no. */
    val isRefreshing: Boolean = false,
    /** La descarga en curso la pidió el operador (gesto de recargar): solo entonces se ve el indicador de pull. */
    val isUserRefresh: Boolean = false,
    val refreshError: DataError? = null,
    val showDatePicker: Boolean = false,
) {
    val dateRange: TripDateRange get() = TripDateRange(today)

    val isToday: Boolean get() = selectedDate == today

    val isTomorrow: Boolean get() = selectedDate == dateRange.tomorrow

    val isYesterday: Boolean get() = selectedDate == dateRange.yesterday

    /** Las descargas al cambiar de día o al abrir van en silencio sobre la caché; el pull solo responde al gesto. */
    val showPullIndicator: Boolean get() = isUserRefreshing && !isInitialLoading

    private val hasCache: Boolean get() = fetchedAt != null

    private val isUserRefreshing: Boolean get() = isRefreshing && isUserRefresh

    /**
     * Carga a pantalla completa: solo si no hay nada que mostrar, la primera vez o al tocar Reintentar. Un día que ya falló
     * conserva su error mientras se reintenta en silencio.
     */
    val isInitialLoading: Boolean get() = !hasCache && (!isDayLoaded || refreshError == null || isUserRefreshing)

    /** Sin caché y sin poder descargar: pantalla de error con Reintentar. */
    val blockingError: DataError? get() = refreshError?.takeIf { !hasCache && !isInitialLoading }

    val isEmpty: Boolean get() = hasCache && trips.isEmpty()

    /** Hay caché pero la última actualización falló: "Sin conexión — datos de HH:MM". */
    val staleSince: Instant? get() = fetchedAt?.takeIf { refreshError != null && !isUserRefreshing }
}
