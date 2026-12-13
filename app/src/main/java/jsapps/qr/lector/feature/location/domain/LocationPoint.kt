package jsapps.qr.lector.feature.location.domain

import jsapps.qr.lector.core.common.GeoPoint
import java.time.Instant

/** Punto aceptado y listo para `POST /app/posiciones` (APP-OPERADOR-API.md §3.12). */
data class LocationPoint(
    val lat: Double,
    val lng: Double,
    val speedKmh: Double?,
    val bearing: Double?,
    val accuracyMeters: Double?,
    val battery: Int?,
    val recordedAt: Instant,
) {
    val geoPoint: GeoPoint get() = GeoPoint(lat, lng)
}
