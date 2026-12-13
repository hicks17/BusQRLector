package jsapps.qr.lector.feature.device.data

import jsapps.qr.lector.feature.device.data.remote.dto.CommandAnswerDto
import jsapps.qr.lector.feature.device.data.remote.dto.HeartbeatRequestDto
import jsapps.qr.lector.feature.device.domain.CommandAnswer
import jsapps.qr.lector.feature.device.domain.HeartbeatReport

// Límites del esquema del servidor: red ≤ 20, version_app ≤ 30, bateria 0–100. Fuera de rango el latido entero da 400.
private const val MAX_NETWORK_LENGTH = 20
private const val MAX_VERSION_LENGTH = 30

internal fun HeartbeatReport.toDto() = HeartbeatRequestDto(
    battery = battery?.takeIf { it in 0..100 },
    charging = charging,
    gpsActive = gpsActive,
    backgroundLocationAllowed = backgroundLocationAllowed,
    network = network.take(MAX_NETWORK_LENGTH),
    appVersion = appVersion.take(MAX_VERSION_LENGTH),
)

internal fun CommandAnswer.toDto(commandId: Long): CommandAnswerDto {
    val fix = location?.takeIf { it.lat in -90.0..90.0 && it.lng in -180.0..180.0 }
    return CommandAnswerDto(
        commandId = commandId,
        lat = fix?.lat,
        lng = fix?.lng,
        accuracyMeters = fix?.accuracyMeters?.toDouble()?.takeIf { it >= 0 },
        battery = battery?.takeIf { it in 0..100 },
        gpsActive = gpsActive,
        network = network.take(MAX_NETWORK_LENGTH),
        appVersion = appVersion.take(MAX_VERSION_LENGTH),
    )
}
