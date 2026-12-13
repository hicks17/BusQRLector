package jsapps.qr.lector.feature.trips.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Cuerpo de confirmar / inicio-recorrido / paradas (APP-OPERADOR-API.md §3.6–3.8). `lat`/`lng` se omiten si no hay
 * ubicación: el servidor acepta el campo ausente, no `null`.
 */
@Serializable
data class TripEventBodyDto(
    @SerialName("fecha") val date: String,
    @SerialName("lat") val lat: Double? = null,
    @SerialName("lng") val lng: Double? = null,
)

/** `POST /app/viajes/:id/finalizar` (§3.9). */
@Serializable
data class FinishTripBodyDto(
    @SerialName("fecha") val date: String,
    @SerialName("pasajeros") val passengers: Int,
    @SerialName("km") val km: Double? = null,
)

/** `POST /app/viajes/:id/notas` (§3.10). Sin fecha: el servidor la registra al recibirla. */
@Serializable
data class NoteBodyDto(
    @SerialName("nota") val note: String,
)

/**
 * `POST /app/viajes/:id/incidencias` (§3.11). Rápida (`viaje_incidencia_tipo_id`), formal (causa + efecto) o ambas. Los
 * campos sin valor se omiten.
 */
@Serializable
data class IncidentBodyDto(
    @SerialName("viaje_incidencia_tipo_id") val typeId: Long? = null,
    @SerialName("incidente_causa_id") val causeId: Long? = null,
    @SerialName("incidente_efecto_id") val effectId: Long? = null,
    @SerialName("comentario") val comment: String? = null,
    @SerialName("lat") val lat: Double? = null,
    @SerialName("lng") val lng: Double? = null,
    @SerialName("fecha") val date: String,
)
