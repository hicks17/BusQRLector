package jsapps.qr.lector.feature.auth.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LoginRequestDto(
    @SerialName("numero_empleado") val employeeNumber: String,
    @SerialName("password") val password: String,
    @SerialName("device_id") val deviceId: String,
    @SerialName("empresa_id") val companyId: Long? = null,
    @SerialName("modelo") val model: String? = null,
    @SerialName("so") val os: String? = null,
    @SerialName("so_version") val osVersion: String? = null,
    @SerialName("version_app") val appVersion: String? = null,
    @SerialName("push_token") val pushToken: String? = null,
)
