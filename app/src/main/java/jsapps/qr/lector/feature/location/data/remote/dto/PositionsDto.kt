package jsapps.qr.lector.feature.location.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** `POST /app/posiciones` (APP-OPERADOR-API.md §3.12): 1–500 puntos. */
@Serializable
data class PositionsRequestDto(
    @SerialName("puntos") val points: List<PositionDto>,
)

/** Los opcionales en null se omiten (`explicitNulls = false`); el servidor los acepta como `null` o ausentes. */
@Serializable
data class PositionDto(
    @SerialName("lat") val lat: Double,
    @SerialName("lng") val lng: Double,
    @SerialName("velocidad") val speedKmh: Double? = null,
    @SerialName("rumbo") val bearing: Double? = null,
    @SerialName("precision") val accuracyMeters: Double? = null,
    @SerialName("bateria") val battery: Int? = null,
    @SerialName("fecha") val date: String,
)

/** Todo opcional: con un 200 los puntos ya están en el servidor aunque la respuesta cambie de forma. */
@Serializable
data class PositionsResponseDto(
    @SerialName("recibidos") val received: Int? = null,
    @SerialName("guardados") val saved: Int? = null,
    @SerialName("descartados") val discarded: JsonElement? = null,
    @SerialName("viaje_id") val tripId: Long? = null,
    @SerialName("ultima_fecha") val lastDate: String? = null,
    /** Comandos remotos (§4): se leen con RemoteCommandParser, que ignora los mal formados. */
    @SerialName("comandos") val commands: JsonElement? = null,
)
