package jsapps.qr.lector.feature.location.domain

import java.time.Instant

/**
 * Qué lecturas se encolan (§6.2): fuera las de precisión peor que `config.precision_maxima_m` y las de 0,0. Además se
 * acotan los campos a los rangos del esquema del servidor: un solo punto inválido hace que rechace el lote completo con 400.
 */
object PointFilter {

    private const val MAX_SPEED_KMH = 400.0
    private const val MPS_TO_KMH = 3.6

    fun accept(fix: RawFix, maxAccuracyMeters: Int, battery: Int?): LocationPoint? {
        if (fix.lat.isNaN() || fix.lng.isNaN()) return null
        if (fix.lat !in -90.0..90.0 || fix.lng !in -180.0..180.0) return null
        if (fix.lat == 0.0 && fix.lng == 0.0) return null
        val accuracy = fix.accuracyMeters?.toDouble()?.takeIf { !it.isNaN() && it >= 0 }
        if (accuracy != null && accuracy > maxAccuracyMeters) return null
        return LocationPoint(
            lat = fix.lat,
            lng = fix.lng,
            speedKmh = fix.speedMetersPerSecond?.toDouble()
                ?.takeIf { !it.isNaN() && it >= 0 }
                ?.let { it * MPS_TO_KMH }
                ?.takeIf { it <= MAX_SPEED_KMH },
            bearing = fix.bearingDegrees?.toDouble()?.takeIf { !it.isNaN() && it in 0.0..360.0 },
            accuracyMeters = accuracy,
            battery = battery?.takeIf { it in 0..100 },
            recordedAt = Instant.ofEpochMilli(fix.timeMillis),
        )
    }
}
