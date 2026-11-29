package jsapps.qr.lector.feature.trips.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.core.common.ServerTime
import jsapps.qr.lector.feature.trips.domain.TripDateRange
import jsapps.qr.lector.feature.trips.domain.TripDay
import jsapps.qr.lector.feature.trips.domain.TripRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ServicesViewModel @Inject constructor(
    private val tripRepository: TripRepository,
    private val clock: Clock,
) : ViewModel(), ServicesActions {

    /** Día elegido junto con sus datos: por separado, entre uno y otro la pantalla parecía un día sin caché. */
    private data class Selection(val today: LocalDate, val date: LocalDate, val day: TripDay)

    private data class RefreshStatus(
        val isRefreshing: Boolean = false,
        val userInitiated: Boolean = false,
        /** De la última descarga terminada; se conserva mientras se reintenta. */
        val error: DataError? = null,
    )

    private val today = MutableStateFlow(ServerTime.today(clock))
    private val selectedDate = MutableStateFlow(today.value)
    private val refreshStatuses = MutableStateFlow<Map<LocalDate, RefreshStatus>>(emptyMap())
    private val showDatePicker = MutableStateFlow(false)
    private val downloads = mutableMapOf<LocalDate, Job>()

    /** Ayer, hoy y mañana se observan siempre: al tocar un chip la lista ya está en memoria. */
    private val quickDays: StateFlow<Map<LocalDate, TripDay>> = today.flatMapLatest { day ->
        combine(quickDates(day).map(tripRepository::observeDay)) { days -> days.associateBy(TripDay::date) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Hasta que responde el día nuevo se sigue viendo el anterior, con su chip. */
    private val selection: Flow<Selection> = combine(today, selectedDate) { today, date -> today to date }
        .distinctUntilChanged()
        .flatMapLatest { (today, date) ->
            val day = if (date in quickDates(today)) quickDays.mapNotNull { it[date] } else tripRepository.observeDay(date)
            day.map { Selection(today, date, it) }
        }

    val uiState: StateFlow<ServicesScreenState> = combine(
        selection,
        refreshStatuses,
        showDatePicker,
    ) { (today, date, day), statuses, picker ->
        val refresh = statuses[date] ?: RefreshStatus()
        ServicesScreenState(
            today = today,
            selectedDate = date,
            trips = day.trips,
            fetchedAt = day.fetchedAt,
            isDayLoaded = true,
            isRefreshing = refresh.isRefreshing,
            isUserRefresh = refresh.userInitiated,
            refreshError = refresh.error,
            showDatePicker = picker,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ServicesScreenState(today = today.value, selectedDate = selectedDate.value),
    )

    init {
        download(selectedDate.value)
        prefetchQuickDays()
    }

    override fun onRefresh() {
        // La app puede quedar abierta pasada la medianoche: "Hoy" se recalcula en cada recarga.
        today.value = ServerTime.today(clock)
        download(selectedDate.value, userInitiated = true)
        prefetchQuickDays()
    }

    override fun onSelectYesterday() = onSelectDate(today.value.minusDays(1))

    override fun onSelectToday() = onSelectDate(today.value)

    override fun onSelectTomorrow() = onSelectDate(today.value.plusDays(1))

    override fun onOpenDatePicker() {
        showDatePicker.value = true
    }

    override fun onDismissDatePicker() {
        showDatePicker.value = false
    }

    override fun onSelectDate(date: LocalDate) {
        showDatePicker.value = false
        val target = TripDateRange(today.value).clamp(date)
        if (target == selectedDate.value) return
        // Con caché reciente (la precarga) no se vuelve a pedir al servidor: el pull sigue forzando la descarga.
        if (!isFresh(target)) download(target)
        selectedDate.value = target
    }

    /**
     * Una descarga por día: cambiar de chip no cancela ni repite la que va en curso. El pull muestra su indicador (también
     * sobre una que ya iba en silencio); las demás no se ven si hay algo que mostrar.
     */
    private fun download(date: LocalDate, userInitiated: Boolean = false) {
        if (downloads[date]?.isActive == true) {
            if (userInitiated) updateStatus(date) { it.copy(userInitiated = true) }
            return
        }
        updateStatus(date) { RefreshStatus(isRefreshing = true, userInitiated = userInitiated, error = it.error) }
        downloads[date] = viewModelScope.launch {
            val result = tripRepository.refreshDay(date)
            updateStatus(date) { RefreshStatus(error = (result as? AppResult.Failure)?.error) }
        }
    }

    private fun updateStatus(date: LocalDate, transform: (RefreshStatus) -> RefreshStatus) {
        refreshStatuses.update { it + (date to transform(it[date] ?: RefreshStatus())) }
    }

    private fun prefetchQuickDays() {
        quickDates(today.value).filter { it != selectedDate.value }.forEach { download(it) }
    }

    private fun isFresh(date: LocalDate): Boolean {
        val fetchedAt = quickDays.value[date]?.fetchedAt ?: return false
        return Duration.between(fetchedAt, clock.instant()) < FRESH_FOR
    }

    private fun quickDates(today: LocalDate): List<LocalDate> = listOf(today.minusDays(1), today, today.plusDays(1))

    private companion object {
        /** Antigüedad máxima de la caché para mostrar un día sin volver a descargarlo al tocar su chip. */
        val FRESH_FOR: Duration = Duration.ofMinutes(2)
    }
}
