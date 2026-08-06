package jsapps.qr.lector.domain.model

import com.google.firebase.Timestamp
import jsapps.qr.lector.domain.model.SyncStatus

data class Registers(
    val id: String,
    val passengerName: String,
    val date: Timestamp,
    val unit: String,
    val operator: String,
    val route: String,
    val latitude: Double,
    val longitude: Double,
    val syncStatus: SyncStatus
)