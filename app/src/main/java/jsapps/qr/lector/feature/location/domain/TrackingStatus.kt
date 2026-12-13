package jsapps.qr.lector.feature.location.domain

import jsapps.qr.lector.core.common.GeoPoint
import java.time.Instant

/** Estado en vivo del servicio de ubicación (memoria del proceso; no sobrevive a que lo maten). */
data class TrackingStatus(
    val serviceRunning: Boolean = false,
    val mode: TrackingMode? = null,
    val lastFix: GeoPoint? = null,
    val lastFixAt: Instant? = null,
    val lastUploadAt: Instant? = null,
    val lastUploadFailed: Boolean = false,
)
