package jsapps.qr.lector.feature.location.presentation.status

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import jsapps.qr.lector.core.device.DeviceStatusReader
import jsapps.qr.lector.core.device.NetworkMonitor
import jsapps.qr.lector.feature.device.data.ClockSkewMonitor
import jsapps.qr.lector.feature.location.data.TrackingStatusStore
import jsapps.qr.lector.feature.location.domain.GpsIndicator
import jsapps.qr.lector.feature.location.domain.GpsIndicatorResolver
import jsapps.qr.lector.feature.location.domain.LocationRepository
import jsapps.qr.lector.feature.location.service.TrackingCoordinator
import jsapps.qr.lector.feature.trips.domain.TripRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class GpsStatusViewModel @Inject constructor(
    deviceStatusReader: DeviceStatusReader,
    tripRepository: TripRepository,
    statusStore: TrackingStatusStore,
    networkMonitor: NetworkMonitor,
    locationRepository: LocationRepository,
    clockSkewMonitor: ClockSkewMonitor,
    private val coordinator: TrackingCoordinator,
) : ViewModel() {

    private val device = combine(deviceStatusReader.status, clockSkewMonitor.isSkewed, ::Pair)

    val indicator: StateFlow<GpsIndicator> = combine(
        device,
        tripRepository.observeActiveTrips().map { it.isNotEmpty() },
        statusStore.status,
        networkMonitor.isOnline,
        locationRepository.observePendingPointCount(),
    ) { (device, clockSkewed), hasActiveTrip, tracking, online, queued ->
        GpsIndicatorResolver.resolve(device, hasActiveTrip, tracking, online, queued, clockSkewed)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GpsIndicator.Paused)

    fun restartTracking() {
        coordinator.ensureRunning()
    }
}
