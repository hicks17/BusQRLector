package jsapps.qr.lector.feature.trips.presentation.detail

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import jsapps.qr.lector.core.common.GeoPoint
import jsapps.qr.lector.feature.location.domain.GpsIndicator
import jsapps.qr.lector.feature.trips.domain.Trip
import jsapps.qr.lector.feature.trips.domain.TripStatus
import jsapps.qr.lector.feature.trips.domain.TripStop
import jsapps.qr.lector.presentation.theme.BusQRLectorTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

private object PreviewDetailActions : ServiceDetailActions {
    override fun refresh() = Unit
    override fun onMainAction() = Unit
    override fun onEarlyFinish() = Unit
    override fun onConfirmEarlyFinish() = Unit
    override fun onDismissEarlyFinish() = Unit
    override fun onFinishPassengersChange(value: String) = Unit
    override fun onFinishKmChange(value: String) = Unit
    override fun onUseGpsKm() = Unit
    override fun onSubmitFinish() = Unit
    override fun onDismissFinish() = Unit
    override fun onDismissRejection(actionId: Long) = Unit
    override fun onDismissActionError() = Unit
    override fun onPermissionsRequestHandled() = Unit
    override fun onNextStepShown() = Unit
    override fun updatePassengersCount(count: Int) = Unit
    override fun addPassengerWithoutQr() = Unit
    override fun removePassenger() = Unit
}

@Preview(device = "spec:width=411dp,height=891dp")
@Composable
private fun ServiceDetailContentPreview() {
    val date = LocalDate.of(2026, 11, 28)
    val zone = ZoneId.of("America/Mexico_City")
    val stops = (1..3).map {
        TripStop(
            id = it.toLong(), order = it, name = "Parada $it", reference = null, location = GeoPoint(25.6 + it / 100.0, -100.3),
            estimatedTime = LocalTime.of(7, 10 * it), arrivedAt = null,
        )
    }
    val trip = Trip(
        id = 252, date = date, status = TripStatus.IN_PROGRESS, statusName = "En curso", unconfirmed = false, routeId = 1,
        routeName = "Ruta Apodaca – Parque Industrial", clientName = "Cliente Norte", type = "Entrada", unitId = 3,
        unitName = "MTY-101", plates = "ABC-123-D", scheduledStart = date.atTime(7, 0).atZone(zone),
        scheduledEnd = date.atTime(8, 15).atZone(zone), confirmedAt = null, routeStartedAt = null, startedAt = null,
        finishedAt = null, reportedPassengers = null, traveledKm = null, plannedKm = null, plannedDurationMinutes = null,
        route = emptyList(), stops = stops, fetchedAt = Instant.EPOCH,
    )
    BusQRLectorTheme(dynamicColor = false) {
        ServiceDetailContent(
            tripId = trip.id,
            state = ServiceDetailScreenState(today = date, trip = trip, isLoaded = true, boardedPassengers = 12),
            actions = PreviewDetailActions,
            onBack = {},
            gpsIndicator = GpsIndicator.Sending,
        )
    }
}
