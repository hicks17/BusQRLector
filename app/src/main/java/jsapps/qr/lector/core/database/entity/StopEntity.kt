package jsapps.qr.lector.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** La parada pertenece al trazo, que comparten varios viajes; la llegada es por viaje, de ahí la llave compuesta. */
@Entity(
    tableName = "stops",
    primaryKeys = ["trip_id", "id"],
    foreignKeys = [
        ForeignKey(entity = TripEntity::class, parentColumns = ["id"], childColumns = ["trip_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("trip_id")],
)
data class StopEntity(
    @ColumnInfo(name = "trip_id") val tripId: Long,
    val id: Long,
    @ColumnInfo(name = "stop_order") val order: Int,
    val name: String?,
    val reference: String?,
    val lat: Double,
    val lng: Double,
    @ColumnInfo(name = "estimated_time") val estimatedTime: String?,
    @ColumnInfo(name = "arrived_at") val arrivedAt: String?,
)
