package jsapps.qr.lector.feature.device.data

import jsapps.qr.lector.core.commands.RemoteCommand
import jsapps.qr.lector.core.commands.RemoteCommandParser
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.ServerTime
import jsapps.qr.lector.core.common.map
import jsapps.qr.lector.core.network.ApiCaller
import jsapps.qr.lector.feature.device.data.remote.DeviceApi
import jsapps.qr.lector.feature.device.domain.CommandAnswer
import jsapps.qr.lector.feature.device.domain.DeviceRepository
import jsapps.qr.lector.feature.device.domain.HeartbeatAck
import jsapps.qr.lector.feature.device.domain.HeartbeatReport
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceRepositoryImpl @Inject constructor(
    private val api: DeviceApi,
    private val apiCaller: ApiCaller,
    private val json: Json,
) : DeviceRepository {

    override suspend fun sendHeartbeat(report: HeartbeatReport): AppResult<HeartbeatAck> =
        apiCaller.call { api.heartbeat(report.toDto()) }.map { dto ->
            HeartbeatAck(
                serverTime = ServerTime.parseInstant(dto.serverTime),
                commands = RemoteCommandParser.parseList(dto.commands, json),
            )
        }

    override suspend fun fetchCommands(): AppResult<List<RemoteCommand>> =
        apiCaller.call { api.commands() }.map { RemoteCommandParser.parseList(it.commands, json) }

    override suspend fun answerCommand(commandId: Long, answer: CommandAnswer): AppResult<Unit> =
        apiCaller.call { api.answer(commandId, answer.toDto(commandId)) }.map { }
}
