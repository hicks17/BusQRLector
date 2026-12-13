package jsapps.qr.lector.core.database.entity

import androidx.room.Embedded
import androidx.room.Relation

/**
 * Viaje con sus paradas y su cola leídos en **una sola** consulta (`@Transaction`). Combinar dos Flows de Room por
 * separado no es atómico: al enviar una acción se borra de la cola y se adelanta el viaje en la misma transacción, pero
 * cada Flow vuelve a consultar por su cuenta y por unos milisegundos se veía la cola nueva con el viaje viejo.
 */
data class TripWithStopsAndActions(
    @Embedded val trip: TripEntity,
    @Relation(parentColumn = "id", entityColumn = "trip_id")
    val stops: List<StopEntity>,
    @Relation(parentColumn = "id", entityColumn = "trip_id")
    val actions: List<PendingActionEntity>,
) {
    fun withStops(): TripWithStops = TripWithStops(trip, stops)
}
