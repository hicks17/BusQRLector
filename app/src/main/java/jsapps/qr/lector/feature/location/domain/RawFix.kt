package jsapps.qr.lector.feature.location.domain

/** Lectura del proveedor de ubicación, sin tipos de Android (se prueba en la JVM). */
data class RawFix(
    val lat: Double,
    val lng: Double,
    val accuracyMeters: Float?,
    val speedMetersPerSecond: Float?,
    val bearingDegrees: Float?,
    val timeMillis: Long,
)
