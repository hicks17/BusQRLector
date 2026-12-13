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
    /** Propuesta de contrato (DECISIONES.md): el servidor todavía no la manda. `empresa` ya es el nombre. */
    @SerialName("empresa_info") val companyInfo: CompanyInfoDto? = null,
)

@Serializable
data class CompanyInfoDto(
    @SerialName("activa") val active: Boolean? = null,
    @SerialName("pasajeroQr") val passengerQr: Boolean? = null,
    @SerialName("directions") val directions: Boolean? = null,
)
