package jsapps.qr.lector.testing

import jsapps.qr.lector.core.commands.RemoteCommand
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.MonotonicClock
import jsapps.qr.lector.feature.device.data.socket.CommandSocket
import jsapps.qr.lector.feature.device.data.socket.SocketState
import jsapps.qr.lector.feature.device.domain.CommandAnswer
import jsapps.qr.lector.feature.device.domain.DeviceReports
import jsapps.qr.lector.feature.device.domain.DeviceRepository
import jsapps.qr.lector.feature.device.domain.HeartbeatAck
import jsapps.qr.lector.feature.device.domain.HeartbeatReport
import jsapps.qr.lector.feature.device.domain.PingFix
import jsapps.qr.lector.feature.device.domain.SocketAnswerResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.concurrent.CopyOnWriteArrayList

class FakeMonotonicClock(var millis: Long = 1_000_000) : MonotonicClock {
    override fun elapsedMillis(): Long = millis
}

class FakeDeviceReports : DeviceReports {
    var heartbeat = HeartbeatReport(
        battery = 76, charging = false, gpsActive = true, backgroundLocationAllowed = true, network = "4g",
        appVersion = "1.0.0",
    )

    override fun heartbeat(): HeartbeatReport = heartbeat

    override fun commandAnswer(location: PingFix?) = CommandAnswer(
        location = location, battery = 79, gpsActive = true, network = "4g", appVersion = "1.0.0",
    )
}

class FakeDeviceRepository : DeviceRepository {
    val heartbeats = CopyOnWriteArrayList<HeartbeatReport>()
    val answers = CopyOnWriteArrayList<Pair<Long, CommandAnswer>>()
    var fetchCount = 0
        private set

    var heartbeatResult: AppResult<HeartbeatAck> = AppResult.Success(HeartbeatAck(serverTime = null, commands = emptyList()))
    var commandsResult: AppResult<List<RemoteCommand>> = AppResult.Success(emptyList())

    /** Respuestas por cada intento de contestar, en orden; vacía = éxito. */
    val answerResults = ArrayDeque<AppResult<Unit>>()

    /** Se llama durante el latido, entre la salida y la respuesta (para simular la latencia). */
    var onHeartbeat: () -> Unit = {}

    override suspend fun sendHeartbeat(report: HeartbeatReport): AppResult<HeartbeatAck> {
        heartbeats += report
        onHeartbeat()
        return heartbeatResult
    }

    override suspend fun fetchCommands(): AppResult<List<RemoteCommand>> {
        fetchCount++
        return commandsResult
    }

    override suspend fun answerCommand(commandId: Long, answer: CommandAnswer): AppResult<Unit> {
        answers += commandId to answer
        return answerResults.removeFirstOrNull() ?: AppResult.Success(Unit)
    }
}

class FakeCommandSocket : CommandSocket {
    override val state = MutableStateFlow<SocketState>(SocketState.Idle)
    override val commands = MutableSharedFlow<RemoteCommand>(extraBufferCapacity = 16)

    val connections = CopyOnWriteArrayList<Pair<String, String>>()
    var disconnects = 0
        private set
    val answers = CopyOnWriteArrayList<Long>()

    /** null = sin conexión o sin ack: el procesador contesta por HTTP. */
    var answerResult: SocketAnswerResult? = null

    override fun connect(baseUrl: String, token: String) {
        connections += baseUrl to token
        state.value = SocketState.Connecting
    }

    override fun disconnect() {
        disconnects++
        state.value = SocketState.Idle
    }

    override suspend fun answer(commandId: Long, answer: CommandAnswer): SocketAnswerResult? {
        answers += commandId
        return answerResult
    }
}
