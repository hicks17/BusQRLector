package jsapps.qr.lector.feature.auth.data.mapper

import jsapps.qr.lector.core.common.ServerTime
import jsapps.qr.lector.core.session.CompanyInfo
import jsapps.qr.lector.core.session.Operator
import jsapps.qr.lector.core.session.Session
import jsapps.qr.lector.core.session.TrackingConfig
import jsapps.qr.lector.feature.auth.data.remote.dto.CompanyInfoDto
import jsapps.qr.lector.feature.auth.data.remote.dto.LoginResponseDto
import jsapps.qr.lector.feature.auth.data.remote.dto.OperatorProfileDto
import jsapps.qr.lector.feature.auth.data.remote.dto.TrackingConfigDto
import jsapps.qr.lector.feature.auth.domain.OperatorProfile

fun LoginResponseDto.toSession() = Session(
    token = token,
    operator = Operator(
        id = operator.id,
        employeeNumber = operator.employeeNumber,
        name = operator.name,
        companyId = operator.companyId,
    ),
    deviceRecordId = deviceRecordId,
    config = config.toDomain(),
    expiresIn = expiresIn,
)

fun TrackingConfigDto.toDomain() = TrackingConfig(
    maxBatchSize = maxBatchSize,
    maxAccuracyMeters = maxAccuracyMeters,
    movingIntervalSeconds = movingIntervalSeconds,
    stoppedIntervalSeconds = stoppedIntervalSeconds,
    sendIntervalSeconds = sendIntervalSeconds,
    heartbeatIntervalSeconds = heartbeatIntervalSeconds,
)

fun CompanyInfoDto.toDomain() = CompanyInfo(active = active, passengerQr = passengerQr, directions = directions)

fun OperatorProfileDto.toDomain() = OperatorProfile(
    id = id,
    employeeNumber = employeeNumber,
    name = name,
    phone = phone,
    companyId = companyId,
    companyName = companyName,
    unitId = unitId,
    unitName = unitName,
    plates = plates,
    deviceRecordId = deviceRecordId,
    deviceId = deviceId,
    lastHeartbeat = ServerTime.parseLocal(lastHeartbeat),
)
