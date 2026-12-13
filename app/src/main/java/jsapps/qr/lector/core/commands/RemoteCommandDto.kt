package jsapps.qr.lector.core.commands

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/** `{ "id": 42, "tipo": "ping", "creado": "2026-11-04T10:18:44" }` */
@Serializable
data class RemoteCommandDto(
    @SerialName("id") val id: Long,
    @SerialName("tipo") val type: String,
    @SerialName("creado") val createdAt: String? = null,
)

/**
 * Los comandos viajan dentro de respuestas que importan por otra cosa (puntos, latido): se leen sin fallar. Un comando
 * mal formado se ignora en lugar de invalidar la respuesta, porque con un 200 de posiciones los puntos ya se guardaron.
 */
object RemoteCommandParser {

    fun parseList(element: JsonElement?, json: Json): List<RemoteCommand> =
        (element as? JsonArray)?.mapNotNull { parse(it, json) }.orEmpty()

    fun parse(element: JsonElement?, json: Json): RemoteCommand? {
        if (element !is JsonObject) return null
        val dto = try {
            json.decodeFromJsonElement(RemoteCommandDto.serializer(), element)
        } catch (_: IllegalArgumentException) {
            // SerializationException también es IllegalArgumentException.
            return null
        }
        return dto.takeIf { it.id > 0 }?.let { RemoteCommand(id = it.id, type = it.type) }
    }
}
