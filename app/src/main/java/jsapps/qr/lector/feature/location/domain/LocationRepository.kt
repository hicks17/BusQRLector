package jsapps.qr.lector.feature.location.domain

import kotlinx.coroutines.flow.Flow

/** Cola de puntos GPS (`location_points`) y odómetro de cada viaje iniciado. */
interface LocationRepository {

    /** Encola el punto del operador actual y suma su tramo a los viajes iniciados en ese momento. */
    suspend fun record(point: LocationPoint, activeTripIds: Set<Long>)

    fun observePendingPointCount(): Flow<Int>

    /** Km sumados por GPS desde Iniciar recorrido; null si el viaje no tiene puntos. */
    fun observeTripGpsKm(tripId: Long): Flow<Double?>
}
