package jsapps.qr.lector.feature.location.domain

import jsapps.qr.lector.core.common.GeoPoint
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Haversine; misma fórmula que usa el servidor (`distanciaKm` en AppOperadorController). */
object GeoDistance {
    private const val EARTH_DIAMETER_KM = 12742.0

    fun km(a: GeoPoint, b: GeoPoint): Double {
        val r = Math.PI / 180
        val dLat = (b.lat - a.lat) * r
        val dLng = (b.lng - a.lng) * r
        val h = sin(dLat / 2).pow(2) + cos(a.lat * r) * cos(b.lat * r) * sin(dLng / 2).pow(2)
        return EARTH_DIAMETER_KM * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    fun meters(a: GeoPoint, b: GeoPoint): Double = km(a, b) * 1000
}
