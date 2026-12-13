package jsapps.qr.lector.feature.trips.presentation.list

import androidx.compose.runtime.Stable
import java.time.LocalDate

@Stable
interface ServicesActions {
    fun onRefresh()
    fun onSelectYesterday()
    fun onSelectToday()
    fun onSelectTomorrow()
    fun onOpenDatePicker()
    fun onDismissDatePicker()
    fun onSelectDate(date: LocalDate)
}
