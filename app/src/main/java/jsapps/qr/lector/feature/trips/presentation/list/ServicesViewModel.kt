package jsapps.qr.lector.feature.trips.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.core.common.ServerTime
import jsapps.qr.lector.feature.trips.domain.TripDateRange
import jsapps.qr.lector.feature.trips.domain.TripRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ServicesViewModel @Inject constructor(
    private val tripRepository: TripRepository,
    private val clock: Clock,
) : ViewModel(), ServicesActions {

    private data class RefreshStatus(val isRefreshing: Boolean = false, val error: DataError? = null)

    private val today = MutableStateFlow(ServerTime.today(clock))
    private val selectedDate = MutableStateFlow(today.value)
    private val refreshStatus = MutableStateFlow(RefreshStatus())
    private val showDatePicker = MutableStateFlow(false)
    private var refreshJob: Job? = null

    val uiState: StateFlow<ServicesScreenState> = combine(
        today,
        selectedDate,
        selectedDate.flatMapLatest { tripRepository.observeDay(it) },
        refreshStatus,
        showDatePicker,
    ) { today, date, day, refresh, picker ->
        val sameDay = day.date == date
        ServicesScreenState(
            today = today,
            selectedDate = date,
            trips = if (sameDay) day.trips else emptyList(),
            fetchedAt = if (sameDay) day.fetchedAt else null,
            isDayLoaded = sameDay,
            isRefreshing = refresh.isRefreshing,
            refreshError = refresh.error,
            showDatePicker = picker,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ServicesScreenState(today = today.value, selectedDate = selectedDate.value),
    )

    init {
        refresh()
    }

    override fun onRefresh() {
        // La app puede quedar abierta pasada la medianoche: "Hoy" se recalcula en cada recarga.
        today.value = ServerTime.today(clock)
        refresh()
    }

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
        selectedDate.value = target
        refresh()
    }

    private fun refresh() {
        val date = selectedDate.value
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            refreshStatus.value = RefreshStatus(isRefreshing = true)
            val result = tripRepository.refreshDay(date)
            refreshStatus.value = RefreshStatus(error = (result as? AppResult.Failure)?.error)
        }
    }
}
