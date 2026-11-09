package jsapps.qr.lector.core.database.entity

import androidx.room.Embedded
import androidx.room.Relation

data class TripWithStops(
    @Embedded val trip: TripEntity,
    @Relation(parentColumn = "id", entityColumn = "trip_id")
    val stops: List<StopEntity>,
)
