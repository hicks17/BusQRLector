package jsapps.qr.lector.feature.location.data

import androidx.room.withTransaction
import jsapps.qr.lector.core.common.GeoPoint
import jsapps.qr.lector.core.database.AppDatabase
import jsapps.qr.lector.core.database.dao.LocationPointDao
import jsapps.qr.lector.core.database.entity.LocationPointEntity
import jsapps.qr.lector.core.database.entity.TripOdometerEntity
import jsapps.qr.lector.core.session.SessionManager
import jsapps.qr.lector.feature.location.domain.LocationPoint
import jsapps.qr.lector.feature.location.domain.LocationRepository
import jsapps.qr.lector.feature.location.domain.TripOdometer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class LocationRepositoryImpl @Inject constructor(
    private val db: AppDatabase,
    private val dao: LocationPointDao,
    private val sessionManager: SessionManager,
    private val clock: Clock,
) : LocationRepository {

    override suspend fun record(point: LocationPoint, activeTripIds: Set<Long>) {
        val operatorId = sessionManager.currentSession()?.operator?.id ?: return
        val recordedAt = point.recordedAt.toEpochMilli()
        db.withTransaction {
            val inserted = dao.insert(point.toEntity(operatorId, createdAt = clock.millis())) != -1L
            // Un punto repetido (misma hora) no vuelve a sumar distancia.
            if (inserted) {
                activeTripIds.forEach { tripId -> addToOdometer(tripId, point.geoPoint, recordedAt) }
                dao.trimTo(MAX_QUEUED_POINTS)
            }
        }
    }

    private suspend fun addToOdometer(tripId: Long, location: GeoPoint, recordedAt: Long) {
        val current = dao.odometer(tripId)?.let { row ->
            TripOdometer(
                km = row.km,
                last = if (row.lastLat != null && row.lastLng != null) GeoPoint(row.lastLat, row.lastLng) else null,
                lastTimeMillis = row.lastRecordedAt,
            )
        } ?: TripOdometer()
        val next = current.add(location, recordedAt)
        dao.upsertOdometer(
            TripOdometerEntity(
                tripId = tripId,
                km = next.km,
                lastLat = next.last?.lat,
                lastLng = next.last?.lng,
                lastRecordedAt = next.lastTimeMillis,
            )
        )
    }

    override fun observePendingPointCount(): Flow<Int> = sessionManager.currentOperatorId.flatMapLatest { operatorId ->
        if (operatorId == null) flowOf(0) else dao.observeCount(operatorId)
    }.distinctUntilChanged()

    override fun observeTripGpsKm(tripId: Long): Flow<Double?> = dao.observeOdometerKm(tripId).distinctUntilChanged()

    private fun LocationPoint.toEntity(operatorId: Long, createdAt: Long) = LocationPointEntity(
        operatorId = operatorId,
        lat = lat,
        lng = lng,
        speedKmh = speedKmh,
        bearing = bearing,
        accuracyMeters = accuracyMeters,
        battery = battery,
        recordedAt = recordedAt.toEpochMilli(),
        createdAt = createdAt,
    )

    companion object {
        /** Límite de seguridad de §6.2: arriba de esto se borran los más viejos. */
        const val MAX_QUEUED_POINTS = 50_000
    }
}
