package jsapps.qr.lector.feature.location.domain

import jsapps.qr.lector.core.common.GeoPoint

/**
 * Km sugeridos por GPS: suma Haversine entre puntos aceptados mientras el viaje está iniciado. Se ignoran los tramos que
 * implicarían más de 200 km/h (el mismo umbral con el que el servidor descarta saltos imposibles).
 */
data class TripOdometer(
    val km: Double = 0.0,
    val last: GeoPoint? = null,
    val lastTimeMillis: Long? = null,
) {
    fun add(point: GeoPoint, timeMillis: Long): TripOdometer {
        val previous = last
        val previousTime = lastTimeMillis
        if (previous == null || previousTime == null) return copy(last = point, lastTimeMillis = timeMillis)
        if (timeMillis <= previousTime) return this
        val segmentKm = GeoDistance.km(previous, point)
        val hours = (timeMillis - previousTime) / 3_600_000.0
        val plausible = segmentKm / hours <= MAX_PLAUSIBLE_KMH
        return TripOdometer(
            km = if (plausible) km + segmentKm else km,
            last = point,
            lastTimeMillis = timeMillis,
        )
    }

    companion object {
        const val MAX_PLAUSIBLE_KMH = 200.0
    }
}
