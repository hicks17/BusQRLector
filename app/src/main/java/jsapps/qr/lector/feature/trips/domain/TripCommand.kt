package jsapps.qr.lector.feature.trips.domain

import jsapps.qr.lector.core.common.GeoPoint

/** Lo que el operador hace sobre un viaje. Se guarda en la cola con la hora real del toque. */
sealed interface TripCommand {
    data object Confirm : TripCommand
    data class StartRoute(val location: GeoPoint?) : TripCommand
    data class ArriveAtStop(val stopId: Long, val location: GeoPoint?) : TripCommand

    /** [passengers] 0–500 y [km] 0–5000: lo que valida el servidor. */
    data class Finish(val passengers: Int, val km: Double?) : TripCommand {
        init {
            require(passengers in PASSENGERS_RANGE) { "pasajeros fuera de rango" }
            require(km == null || km in KM_RANGE) { "km fuera de rango" }
        }
    }

    /** `POST /app/viajes/:id/notas` (§3.10): 1–980 caracteres sin contar espacios al inicio y al final. */
    data class AddNote(val text: String) : TripCommand {
        init {
            require(text.trim().length in NOTE_LENGTH) { "nota fuera de rango" }
        }
    }

    /**
     * `POST /app/viajes/:id/incidencias` (§3.11): incidencia rápida ([typeId]), incidente formal ([formal]) o ambos en el
     * mismo envío. Comentario de hasta 300 caracteres.
     */
    data class ReportIncident(
        val typeId: Long?,
        val formal: FormalIncident?,
        val comment: String?,
        val location: GeoPoint?,
    ) : TripCommand {
        init {
            require(typeId != null || formal != null) { "falta el tipo o la causa" }
            require((comment?.trim()?.length ?: 0) <= COMMENT_MAX_LENGTH) { "comentario demasiado largo" }
        }
    }

    /** El efecto es obligatorio cuando hay causa. */
    data class FormalIncident(val causeId: Long, val effectId: Long)

    companion object {
        val PASSENGERS_RANGE = 0..500
        val KM_RANGE = 0.0..5000.0
        val NOTE_LENGTH = 1..980
        const val COMMENT_MAX_LENGTH = 300
    }
}
