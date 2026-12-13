package jsapps.qr.lector.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Último estado del viaje según el servidor. Las fechas se guardan tal cual llegan (hora local de la empresa
 * sin zona) y se interpretan al mapear; `route_json` es el `trazo` `[[lat, lng], ...]`.
 */
@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey val id: Long,
    val date: String,
    @ColumnInfo(name = "status_key") val statusKey: String,
    @ColumnInfo(name = "status_name") val statusName: String,
    val unconfirmed: Boolean,
    @ColumnInfo(name = "route_id") val routeId: Long?,
    @ColumnInfo(name = "route_name") val routeName: String?,
    @ColumnInfo(name = "client_name") val clientName: String?,
    val type: String?,
    @ColumnInfo(name = "unit_id") val unitId: Long?,
    @ColumnInfo(name = "unit_name") val unitName: String?,
    val plates: String?,
    @ColumnInfo(name = "scheduled_start") val scheduledStart: String?,
    @ColumnInfo(name = "scheduled_end") val scheduledEnd: String?,
    @ColumnInfo(name = "confirmed_at") val confirmedAt: String?,
    @ColumnInfo(name = "route_started_at") val routeStartedAt: String?,
    @ColumnInfo(name = "started_at") val startedAt: String?,
    @ColumnInfo(name = "finished_at") val finishedAt: String?,
    @ColumnInfo(name = "reported_passengers") val reportedPassengers: Int?,
    @ColumnInfo(name = "traveled_km") val traveledKm: Double?,
    @ColumnInfo(name = "planned_km") val plannedKm: Double?,
    @ColumnInfo(name = "planned_duration_minutes") val plannedDurationMinutes: Int?,
    @ColumnInfo(name = "route_json") val routeJson: String?,
    @ColumnInfo(name = "fetched_at") val fetchedAt: Long,
)
