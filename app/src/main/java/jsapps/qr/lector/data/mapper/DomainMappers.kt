package jsapps.qr.lector.data.mapper

import jsapps.qr.lector.data.entities.UserDataEntity
import jsapps.qr.lector.data.model.ActionServiceDataDto
import jsapps.qr.lector.data.model.AuthSessionDto
import jsapps.qr.lector.data.model.DriverDataDto
import jsapps.qr.lector.data.model.OtpRequestDto
import jsapps.qr.lector.data.model.PassengerCountDto
import jsapps.qr.lector.data.model.ServiceDetailDto
import jsapps.qr.lector.data.model.ServicesDto
import jsapps.qr.lector.domain.model.ActionServiceResponse
import jsapps.qr.lector.domain.model.AuthSession
import jsapps.qr.lector.domain.model.LatLngDto
import jsapps.qr.lector.domain.model.OtpRequest
import jsapps.qr.lector.domain.model.Service
import jsapps.qr.lector.domain.model.ServiceDto
import jsapps.qr.lector.domain.model.UserData
import jsapps.qr.lector.presentation.screens.services.ServiceCardModel
import org.maplibre.android.geometry.LatLng
import java.time.Instant


fun ServicesDto.toDomain(): ServiceCardModel {
    return ServiceCardModel(
        id = id,
        routeId = routeId,
        status = status,
        startTime = startTime,
        endTime = endTime,
        serviceTitle = "${routeName} (${turn})",
        clientUrl = null,
        clientName = "",
    )
}

fun ServiceDetailDto.toDomain(): Service {
    return Service(
        id = id,
        routeId = routeId,
        routeName = routeName,
        turn = turn,
        polyline = polyline.let { polyline -> polyline?.map { it.toDomain() } },
        startTime = startTime,
        endTime = endTime,
        passengersCount = passengersCount,
        appStartTime = appStartTime,
        appEndTime = appEndTime,
        appConfirmTime = appConfirmTime,
        appOpenTime = appOpenTime,
        appFinishTime = appFinishTime,
        isConfirmed = appConfirmTime != null,
        serviceType = serviceType,
    )
}

fun LatLngDto.toDomain(): LatLng {
    return LatLng(this.latitude, this.longitude)
}

fun ActionServiceDataDto.toDomain(): ActionServiceResponse {
   return ActionServiceResponse(
       serviceId = serviceId,
       status = status,
       dateTime = Instant.parse(timestamp)
   )
}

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

fun UserDataEntity.toDomain(): UserData {
    return UserData(
        userId = userId,
        driverId = driverId,
        unitId = unitId,
        name = name,
        jwt = jwt,
        darkMode = darkMode,
        clientId = clientId,
        clientName = clientName,
        avatarUrl = avatarUrl,
        companyUrl = companyUrl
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

fun ServiceDto.toDomain(): Service {
    return Service(
        id = this.id,
        polyline = this.polyline?.map { it.toDomain() } ?: emptyList(),
        routeId = this.routeId,
        routeName = "Plexco - La Paz",
        turn = "Entrada - Salida",
        startTime = "12:30",
        endTime = "1:00",
        isConfirmed = false,
        passengersCount = 0,
        serviceType = "Medio"
    )
}