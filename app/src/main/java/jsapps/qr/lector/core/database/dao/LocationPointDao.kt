package jsapps.qr.lector.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import jsapps.qr.lector.core.database.entity.LocationPointEntity
import jsapps.qr.lector.core.database.entity.TripOdometerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationPointDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(point: LocationPointEntity): Long

    /** Los más viejos primero (§6.2). */
    @Query("SELECT * FROM location_points WHERE operator_id = :operatorId ORDER BY recorded_at, id LIMIT :limit")
    suspend fun oldest(operatorId: Long, limit: Int): List<LocationPointEntity>

    @Query("DELETE FROM location_points WHERE id IN (:ids)")
    suspend fun delete(ids: List<Long>)

    @Query("SELECT COUNT(*) FROM location_points WHERE operator_id = :operatorId")
    fun observeCount(operatorId: Long): Flow<Int>

    /** Límite de seguridad: si la cola pasa de [max] puntos se borran los más viejos. */
    @Query(
        """
        DELETE FROM location_points WHERE id IN (
            SELECT id FROM location_points ORDER BY recorded_at, id
            LIMIT MAX(0, (SELECT COUNT(*) FROM location_points) - :max)
        )
        """
    )
    suspend fun trimTo(max: Int): Int

    @Query("DELETE FROM location_points")
    suspend fun clear()

    @Query("SELECT * FROM trip_odometers WHERE trip_id = :tripId")
    suspend fun odometer(tripId: Long): TripOdometerEntity?

    @Upsert
    suspend fun upsertOdometer(odometer: TripOdometerEntity)

    @Query("SELECT km FROM trip_odometers WHERE trip_id = :tripId")
    fun observeOdometerKm(tripId: Long): Flow<Double?>

    @Query("DELETE FROM trip_odometers")
    suspend fun clearOdometers()
}
