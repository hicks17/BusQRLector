package jsapps.qr.lector.feature.auth.domain

import java.time.ZonedDateTime

data class OperatorProfile(
    val id: Long,
    val employeeNumber: String,
    val name: String,
    val phone: String?,
    val companyId: Long,
    val companyName: String?,
    val unitId: Long?,
    val unitName: String?,
    val plates: String?,
    val deviceRecordId: Long?,
    val deviceId: String?,
    val lastHeartbeat: ZonedDateTime?,
)
