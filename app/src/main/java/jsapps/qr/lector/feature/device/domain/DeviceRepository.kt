package jsapps.qr.lector.feature.device.domain

import jsapps.qr.lector.core.commands.RemoteCommand
import jsapps.qr.lector.core.common.AppResult

/** Latido y comandos remotos (§3.13–3.15). */
interface DeviceRepository {

    suspend fun sendHeartbeat(report: HeartbeatReport): AppResult<HeartbeatAck>

    suspend fun fetchCommands(): AppResult<List<RemoteCommand>>

    suspend fun answerCommand(commandId: Long, answer: CommandAnswer): AppResult<Unit>
}

/** Estado del celular en el momento de reportarlo. */
interface DeviceReports {
    fun heartbeat(): HeartbeatReport

    fun commandAnswer(location: PingFix?): CommandAnswer
}

/** Ubicación para contestar un ping: fresca (≈ 10 s) o la última conocida; null sin permiso o sin señal. */
fun interface PingLocationProvider {
    suspend fun current(): PingFix?
}

/**
 * Si la respuesta a un ping puede llevar ubicación. El aviso destacado y §6.1 limitan la ubicación a los viajes: fuera de
 * turno el ping se contesta igual (batería, GPS, red) pero sin coordenadas. Ver DECISIONES.md, fase 5.
 */
fun interface LocationSharingPolicy {
    suspend fun canShareLocation(): Boolean
}
