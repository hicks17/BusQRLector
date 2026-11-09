package jsapps.qr.lector.feature.auth.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `GET /app/yo`. `unidad_id`, `unidad`, `placas`, `celular` y `ultimo_latido` pueden ser null. */
@Serializable
data class OperatorProfileDto(
    @SerialName("id") val id: Long,
    @SerialName("numero_empleado") val employeeNumber: String,
    @SerialName("nombre") val name: String,
    @SerialName("celular") val phone: String? = null,
    @SerialName("empresa_id") val companyId: Long,
    @SerialName("empresa") val companyName: String? = null,
    @SerialName("unidad_id") val unitId: Long? = null,
    @SerialName("unidad") val unitName: String? = null,
    @SerialName("placas") val plates: String? = null,
    @SerialName("dispositivo_id") val deviceRecordId: Long? = null,
    @SerialName("device_id") val deviceId: String? = null,
    @SerialName("ultimo_latido") val lastHeartbeat: String? = null,
)
