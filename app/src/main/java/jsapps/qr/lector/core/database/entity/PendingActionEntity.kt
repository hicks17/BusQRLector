package jsapps.qr.lector.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Cola de acciones del viaje. `id` autoincremental = orden FIFO. `body_json` es el cuerpo exacto que se envía, armado al
 * momento del toque (fecha real del evento). Sin FK a `trips`: la caché de viajes se poda y la cola no se puede perder.
 */
@Entity(
    tableName = "pending_actions",
    indices = [Index("trip_id"), Index("operator_id", "state")],
)
data class PendingActionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "operator_id") val operatorId: Long,
    @ColumnInfo(name = "trip_id") val tripId: Long,
    val type: String,
    @ColumnInfo(name = "stop_id") val stopId: Long?,
    val passengers: Int?,
    val km: Double?,
    @ColumnInfo(name = "body_json") val bodyJson: String,
    @ColumnInfo(name = "event_at") val eventAt: Long,
    val state: String,
    val attempts: Int = 0,
    @ColumnInfo(name = "last_error_code") val lastErrorCode: String? = null,
    @ColumnInfo(name = "last_error") val lastError: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
) {
    companion object {
        const val TYPE_CONFIRM = "confirmar"
        const val TYPE_START_ROUTE = "inicio_recorrido"
        const val TYPE_ARRIVE_STOP = "parada"
        const val TYPE_FINISH = "finalizar"
        const val TYPE_NOTE = "nota"
        const val TYPE_INCIDENT = "incidencia"

        const val STATE_PENDING = "pending"
        const val STATE_REJECTED = "rejected"
    }
}
