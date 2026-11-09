package jsapps.qr.lector.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Cola `location_points` (§6.2). La llave única (operador, hora del punto) evita duplicados igual que el servidor;
 * el operador evita mandar puntos de otro con el token equivocado tras un 401.
 */
@Entity(
    tableName = "location_points",
    indices = [Index(value = ["operator_id", "recorded_at"], unique = true)],
)
data class LocationPointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "operator_id") val operatorId: Long,
    val lat: Double,
    val lng: Double,
    @ColumnInfo(name = "speed_kmh") val speedKmh: Double?,
    val bearing: Double?,
    @ColumnInfo(name = "accuracy_m") val accuracyMeters: Double?,
    val battery: Int?,
    @ColumnInfo(name = "recorded_at") val recordedAt: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

/** Km por GPS del viaje desde Iniciar recorrido (los puntos se borran al enviarse, el acumulado no). */
@Entity(tableName = "trip_odometers")
data class TripOdometerEntity(
    @PrimaryKey @ColumnInfo(name = "trip_id") val tripId: Long,
    val km: Double,
    @ColumnInfo(name = "last_lat") val lastLat: Double?,
    @ColumnInfo(name = "last_lng") val lastLng: Double?,
    @ColumnInfo(name = "last_recorded_at") val lastRecordedAt: Long?,
)
