package jsapps.qr.lector.feature.device.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** `POST /app/latido`: todo opcional y el servidor NO acepta null; los null se omiten (`explicitNulls = false`). */
@Serializable
data class HeartbeatRequestDto(
    @SerialName("bateria") val battery: Int? = null,
    @SerialName("cargando") val charging: Boolean? = null,
    @SerialName("gps_activo") val gpsActive: Boolean? = null,
    @SerialName("permiso_segundo_plano") val backgroundLocationAllowed: Boolean? = null,
    @SerialName("red") val network: String? = null,
    @SerialName("version_app") val appVersion: String? = null,
)

/** `comandos` se lee aparte (RemoteCommandParser) para que un comando raro no tire `hora_servidor`. */
@Serializable
data class HeartbeatResponseDto(
    @SerialName("ok") val ok: Boolean? = null,
    @SerialName("hora_servidor") val serverTime: String? = null,
    @SerialName("comandos") val commands: JsonElement? = null,
)

@Serializable
data class CommandsResponseDto(
    @SerialName("comandos") val commands: JsonElement? = null,
)

/**
 * Cuerpo de `POST /app/comandos/:id/respuesta` y del evento de socket `comando_respuesta`. Por HTTP el servidor ignora
 * `comando_id` (va en la ruta); por socket es obligatorio.
 */
@Serializable
data class CommandAnswerDto(
    @SerialName("comando_id") val commandId: Long,
    @SerialName("lat") val lat: Double? = null,
    @SerialName("lng") val lng: Double? = null,
    @SerialName("precision") val accuracyMeters: Double? = null,
    @SerialName("bateria") val battery: Int? = null,
    @SerialName("gps_activo") val gpsActive: Boolean? = null,
    @SerialName("red") val network: String? = null,
    @SerialName("version_app") val appVersion: String? = null,
)

/** Respuesta HTTP y ack del socket: `{ ok, comando_id, segundos_respuesta }` o `{ message, codigo }`. */
@Serializable
data class CommandAnswerResponseDto(
    @SerialName("ok") val ok: Boolean? = null,
    @SerialName("comando_id") val commandId: Long? = null,
    @SerialName("segundos_respuesta") val responseSeconds: Double? = null,
    @SerialName("message") val message: String? = null,
    @SerialName("codigo") val code: String? = null,
)
