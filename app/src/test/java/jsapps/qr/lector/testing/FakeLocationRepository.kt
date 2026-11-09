package jsapps.qr.lector.testing

import jsapps.qr.lector.feature.location.domain.LocationPoint
import jsapps.qr.lector.feature.location.domain.LocationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeLocationRepository : LocationRepository {

    data class Recorded(val point: LocationPoint, val activeTripIds: Set<Long>)

    val recorded = mutableListOf<Recorded>()
    val gpsKm = MutableStateFlow<Map<Long, Double>>(emptyMap())

    override suspend fun record(point: LocationPoint, activeTripIds: Set<Long>) {
        recorded += Recorded(point, activeTripIds)
    }

    val pendingPointCount = MutableStateFlow(0)

    override fun observePendingPointCount(): Flow<Int> = pendingPointCount

    override fun observeTripGpsKm(tripId: Long): Flow<Double?> = gpsKm.map { it[tripId] }
}
