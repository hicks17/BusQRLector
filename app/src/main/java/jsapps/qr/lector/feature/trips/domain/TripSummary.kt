package jsapps.qr.lector.feature.trips.domain

/** Card de resumen del viaje terminado (decisión del prompt: km del servidor → estimado por GPS → planeado). */
data class TripSummary(
    val reportedPassengers: Int?,
    val registeredStops: Int,
    val totalStops: Int,
    val km: Double?,
    val kmSource: KmSource?,
) {
    enum class KmSource { REPORTED, GPS_ESTIMATE, PLANNED }

    companion object {
        fun of(trip: Trip, gpsEstimateKm: Double? = null): TripSummary {
            val (km, source) = when {
                trip.traveledKm != null -> trip.traveledKm to KmSource.REPORTED
                gpsEstimateKm != null -> gpsEstimateKm to KmSource.GPS_ESTIMATE
                trip.plannedKm != null -> trip.plannedKm to KmSource.PLANNED
                else -> null to null
            }
            return TripSummary(
                reportedPassengers = trip.reportedPassengers,
                registeredStops = trip.registeredStops,
                totalStops = trip.stops.size,
                km = km,
                kmSource = source,
            )
        }
    }
}
