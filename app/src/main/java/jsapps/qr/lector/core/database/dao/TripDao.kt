package jsapps.qr.lector.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import jsapps.qr.lector.core.database.entity.DayFetchEntity
import jsapps.qr.lector.core.database.entity.DayTripEntity
import jsapps.qr.lector.core.database.entity.StopEntity
import jsapps.qr.lector.core.database.entity.TripEntity
import jsapps.qr.lector.core.database.entity.TripWithStops
import jsapps.qr.lector.core.database.entity.TripWithStopsAndActions
import kotlinx.coroutines.flow.Flow

@Dao
interface TripDao {

    @Transaction
    @Query(
        """
        SELECT trips.* FROM trips
        INNER JOIN day_trips ON day_trips.trip_id = trips.id
        WHERE day_trips.query_date = :date
        ORDER BY day_trips.position
        """
    )
    fun observeDay(date: String): Flow<List<TripWithStops>>

    @Query("SELECT fetched_at FROM day_fetches WHERE query_date = :date")
    fun observeFetchedAt(date: String): Flow<Long?>

    @Transaction
    @Query("SELECT * FROM trips WHERE id = :tripId")
    fun observeTrip(tripId: Long): Flow<TripWithStops?>

    /** Viajes que están o pueden quedar iniciados con la cola (un "Iniciar recorrido" pendiente sobre uno confirmado). */
    @Transaction
    @Query("SELECT * FROM trips WHERE status_key IN ('confirmado', 'en_traslado', 'en_curso') ORDER BY id")
    fun observeOpenTrips(): Flow<List<TripWithStops>>

    /** Igual que [observeOpenTrips] pero con la cola en la misma lectura: decide si el servicio de ubicación corre. */
    @Transaction
    @Query("SELECT * FROM trips WHERE status_key IN ('confirmado', 'en_traslado', 'en_curso') ORDER BY id")
    fun observeOpenTripsWithActions(): Flow<List<TripWithStopsAndActions>>

    @Query("SELECT date FROM trips WHERE id = :tripId")
    suspend fun getTripDate(tripId: Long): String?

    @Upsert
    suspend fun upsertTrips(trips: List<TripEntity>)

    @Query("DELETE FROM stops WHERE trip_id IN (:tripIds)")
    suspend fun deleteStopsOf(tripIds: List<Long>)

    @Insert
    suspend fun insertStops(stops: List<StopEntity>)

    @Query("DELETE FROM day_trips WHERE query_date = :date")
    suspend fun clearDay(date: String)

    @Insert
    suspend fun insertDayTrips(rows: List<DayTripEntity>)

    @Upsert
    suspend fun upsertDayFetch(fetch: DayFetchEntity)

    @Query("DELETE FROM day_trips WHERE query_date < :from OR query_date > :to")
    suspend fun deleteDaysOutside(from: String, to: String)

    @Query("DELETE FROM day_fetches WHERE query_date < :from OR query_date > :to")
    suspend fun deleteFetchesOutside(from: String, to: String)

    @Query("DELETE FROM trips WHERE id NOT IN (SELECT trip_id FROM day_trips)")
    suspend fun deleteOrphanTrips()

    /**
     * Reemplaza lo que se sabe de [date] con la respuesta del servidor. Los viajes que dejaron de aparecer en
     * cualquier fecha se borran (con sus paradas); los que siguen en otra fecha se conservan.
     */
    @Transaction
    suspend fun replaceDay(date: String, fetchedAt: Long, trips: List<TripEntity>, stops: List<StopEntity>) {
        upsertTrips(trips)
        val tripIds = trips.map { it.id }
        if (tripIds.isNotEmpty()) {
            deleteStopsOf(tripIds)
            insertStops(stops)
        }
        clearDay(date)
        insertDayTrips(trips.mapIndexed { index, trip -> DayTripEntity(queryDate = date, tripId = trip.id, position = index) })
        upsertDayFetch(DayFetchEntity(queryDate = date, fetchedAt = fetchedAt))
        deleteOrphanTrips()
    }

    @Transaction
    suspend fun pruneOutside(from: String, to: String) {
        deleteDaysOutside(from, to)
        deleteFetchesOutside(from, to)
        deleteOrphanTrips()
    }

    // Al enviar una acción con éxito se adelanta la caché para que la UI no regrese al estatus anterior mientras llega
    // la recarga del servidor. `status_name = ''` = nombre desconocido hasta esa recarga. Cada UPDATE exige el estatus
    // de origen, igual que el servidor, para no retroceder un viaje que la caché ya tiene más adelante.

    @Query(
        """
        UPDATE trips SET status_key = 'confirmado', status_name = '', confirmed_at = COALESCE(confirmed_at, :at)
        WHERE id = :tripId AND status_key = 'programado'
        """
    )
    suspend fun markConfirmed(tripId: Long, at: String)

    @Query(
        """
        UPDATE trips SET status_key = 'en_traslado', status_name = '', route_started_at = COALESCE(route_started_at, :at)
        WHERE id = :tripId AND status_key = 'confirmado'
        """
    )
    suspend fun markRouteStarted(tripId: Long, at: String)

    @Query("UPDATE stops SET arrived_at = COALESCE(arrived_at, :at) WHERE trip_id = :tripId AND id = :stopId")
    suspend fun markStopArrived(tripId: Long, stopId: Long, at: String)

    @Query(
        """
        UPDATE trips SET status_key = 'en_curso', status_name = '', started_at = COALESCE(started_at, :at)
        WHERE id = :tripId AND status_key = 'en_traslado'
        """
    )
    suspend fun markFirstStopReached(tripId: Long, at: String)

    @Query(
        """
        UPDATE trips SET status_key = 'terminado', status_name = '', finished_at = COALESCE(finished_at, :at),
            reported_passengers = :passengers, traveled_km = COALESCE(:km, traveled_km)
        WHERE id = :tripId AND status_key IN ('en_traslado', 'en_curso')
        """
    )
    suspend fun markFinished(tripId: Long, at: String, passengers: Int?, km: Double?)

    @Query("DELETE FROM day_fetches")
    suspend fun clearFetches()

    @Query("DELETE FROM day_trips")
    suspend fun clearDayTrips()

    @Query("DELETE FROM trips")
    suspend fun clearTrips()

    @Transaction
    suspend fun clearAll() {
        clearFetches()
        clearDayTrips()
        clearTrips()
    }
}
