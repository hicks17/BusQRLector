package jsapps.qr.lector.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class ApiErrorDto(
    @SerialName("message") val message: String? = null,
    @SerialName("codigo") val codigo: String? = null,
    @SerialName("errores") val errores: JsonElement? = null,
)
