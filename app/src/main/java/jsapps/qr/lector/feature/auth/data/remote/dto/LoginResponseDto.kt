package jsapps.qr.lector.feature.auth.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LoginResponseDto(
    @SerialName("token") val token: String,
    @SerialName("expira_en") val expiresIn: String? = null,
    @SerialName("operador") val operator: LoginOperatorDto,
    @SerialName("dispositivo_id") val deviceRecordId: Long,
    @SerialName("config") val config: TrackingConfigDto = TrackingConfigDto(),
)

@Serializable
data class LoginOperatorDto(
    @SerialName("id") val id: Long,
    @SerialName("numero_empleado") val employeeNumber: String,
    @SerialName("nombre") val name: String,
    @SerialName("empresa_id") val companyId: Long,
)

/** Los valores por defecto son los documentados en APP-OPERADOR-API.md §3.1, por si el servidor omite alguno. */
@Serializable
data class TrackingConfigDto(
    @SerialName("lote_maximo") val maxBatchSize: Int = 500,
    @SerialName("precision_maxima_m") val maxAccuracyMeters: Int = 50,
    @SerialName("intervalo_movimiento_s") val movingIntervalSeconds: Int = 10,
    @SerialName("intervalo_detenido_s") val stoppedIntervalSeconds: Int = 60,
    @SerialName("intervalo_envio_s") val sendIntervalSeconds: Int = 15,
    @SerialName("intervalo_latido_s") val heartbeatIntervalSeconds: Int = 60,
)
