package jsapps.qr.lector.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Qué viajes devolvió `GET /app/viajes?fecha=` para cada fecha consultada y en qué orden. Hace falta aparte de
 * `trips.date` porque la consulta de hoy incluye viajes de ayer que siguen activos.
 */
@Entity(
    tableName = "day_trips",
    primaryKeys = ["query_date", "trip_id"],
    foreignKeys = [
        ForeignKey(entity = TripEntity::class, parentColumns = ["id"], childColumns = ["trip_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("trip_id")],
)
data class DayTripEntity(
    @ColumnInfo(name = "query_date") val queryDate: String,
    @ColumnInfo(name = "trip_id") val tripId: Long,
    val position: Int,
)

/** Hora de la última descarga correcta de una fecha, aunque haya venido vacía ("Sin conexión — datos de HH:MM"). */
@Entity(tableName = "day_fetches")
data class DayFetchEntity(
    @PrimaryKey @ColumnInfo(name = "query_date") val queryDate: String,
    @ColumnInfo(name = "fetched_at") val fetchedAt: Long,
)
