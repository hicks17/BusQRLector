package jsapps.qr.lector.feature.location.data

import jsapps.qr.lector.core.common.GeoPoint
import jsapps.qr.lector.feature.location.domain.TrackingMode
import jsapps.qr.lector.feature.location.domain.TrackingStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TrackingStatusStore @Inject constructor() {

    private val _status = MutableStateFlow(TrackingStatus())
    val status: StateFlow<TrackingStatus> = _status.asStateFlow()

    fun serviceStarted() = _status.update { it.copy(serviceRunning = true) }

    fun serviceStopped() = _status.update { it.copy(serviceRunning = false, mode = null) }

    fun modeChanged(mode: TrackingMode) = _status.update { it.copy(mode = mode) }

    fun fixAccepted(location: GeoPoint, at: Instant) = _status.update { it.copy(lastFix = location, lastFixAt = at) }

    fun uploadSucceeded(at: Instant) = _status.update { it.copy(lastUploadAt = at, lastUploadFailed = false) }

    fun uploadFailed() = _status.update { it.copy(lastUploadFailed = true) }
}
