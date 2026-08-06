package jsapps.qr.lector.presentation.screens.services

import java.time.LocalDate

data class ServicesScreenState(
    val services: List<ServiceCardModel> = emptyList(),
    val selectedDate: LocalDate = LocalDate.now(),

    val isLoadingServices: Boolean = false,
    val isLoadingServicesByDay: Boolean = false,
    val startingServiceId: Int? = null,
    val selectedDay: LocalDate,
    val error: String? = null
)