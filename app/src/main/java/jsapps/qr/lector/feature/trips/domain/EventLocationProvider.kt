package jsapps.qr.lector.feature.trips.domain

import jsapps.qr.lector.core.common.GeoPoint

/**
 * Ubicación para sellar una acción del viaje sin hacer esperar al operador: la reciente si la hay, si no una lectura con
 * tope de unos segundos. null sin permiso o sin señal (el servidor acepta lat/lng ausentes).
 */
fun interface EventLocationProvider {
    suspend fun current(): GeoPoint?
}
