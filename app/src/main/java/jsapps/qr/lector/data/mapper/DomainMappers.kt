package jsapps.qr.lector.data.mapper

import jsapps.qr.lector.data.model.AuthSessionDto
import jsapps.qr.lector.data.model.DriverDataDto
import jsapps.qr.lector.data.model.OtpRequestDto
import jsapps.qr.lector.data.model.PassengerCountDto
import jsapps.qr.lector.domain.model.AuthSession
import jsapps.qr.lector.domain.model.OtpRequest
import jsapps.qr.lector.domain.model.UserData

fun AuthSessionDto.toDomain(): AuthSession {
    return AuthSession(
        token = token,
        userId = userId,
        userName = userName,
        driverId = driverId,
        unitId = unitId,
        clientId = clientId,
        clientName = clientName
    )
}

fun DriverDataDto.toDomain(): UserData {
    return UserData(
        driverId = driverId,
        name = name,
        unitId = unitId,
        clientId = clientId,
        clientName = clientName,
        avatarUrl = avatarUrl,
        companyUrl = companyUrl
    )
}

fun OtpRequestDto.toDomain(): OtpRequest {
    return OtpRequest(
        requestId = requestId,
        expiresIn = expiresIn
    )
}

fun PassengerCountDto.toDomain(): Int = passengersCount

