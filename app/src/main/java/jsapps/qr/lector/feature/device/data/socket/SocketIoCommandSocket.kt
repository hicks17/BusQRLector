package jsapps.qr.lector.feature.device.data.socket

import android.util.Log
import io.socket.client.Ack
import io.socket.client.IO
import io.socket.client.Socket
import io.socket.engineio.client.transports.WebSocket
import jsapps.qr.lector.core.commands.RemoteCommand
import jsapps.qr.lector.core.commands.RemoteCommandParser
import jsapps.qr.lector.core.common.ApiErrorCode
import jsapps.qr.lector.core.network.ServerUrl
import jsapps.qr.lector.feature.device.data.remote.dto.CommandAnswerResponseDto
import jsapps.qr.lector.feature.device.data.toDto
import jsapps.qr.lector.feature.device.domain.CommandAnswer
import jsapps.qr.lector.feature.device.domain.SocketAnswerResult
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.json.JSONException
import org.json.JSONObject
import java.net.URI
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class SocketIoCommandSocket @Inject constructor(
    okHttpClient: OkHttpClient,
    private val json: Json,
) : CommandSocket {

    /**
     * Mismo pool y hilos que Retrofit, sin sus interceptores: el token va en `auth` del handshake, no en un header, y
     * la URL ya es la efectiva (no hay que reescribirla).
     */
    private val client: OkHttpClient = okHttpClient.newBuilder()
        .apply {
            interceptors().clear()
            networkInterceptors().clear()
        }
        .build()

    private val lock = Any()
    private var socket: Socket? = null

    private val _state = MutableStateFlow<SocketState>(SocketState.Idle)
    override val state: StateFlow<SocketState> = _state.asStateFlow()

    private val _commands = MutableSharedFlow<RemoteCommand>(
        extraBufferCapacity = COMMAND_BUFFER,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    override val commands: Flow<RemoteCommand> = _commands.asSharedFlow()

    override fun connect(baseUrl: String, token: String) {
        synchronized(lock) {
            closeLocked()
            _state.value = SocketState.Connecting
            val target = SocketTarget.from(baseUrl)
            if (target == null) {
                _state.value = SocketState.Failed(SocketFailure.CONNECTION_LOST)
                return
            }
            val options = IO.Options.builder()
                .setForceNew(true)
                .setReconnection(false)
                .setTransports(arrayOf(WebSocket.NAME))
                .setPath(target.path)
                .setTimeout(CONNECT_TIMEOUT_MS)
                .setAuth(mapOf(AUTH_TOKEN to token))
                .build()
                .apply {
                    webSocketFactory = client
                    callFactory = client
                }
            val created = IO.socket(target.origin, options)
            // Cada listener revisa que siga siendo el socket actual: uno viejo puede avisar tarde de su cierre.
            created.on(Socket.EVENT_CONNECT) { updateIfCurrent(created, SocketState.Connected) }
            created.on(Socket.EVENT_CONNECT_ERROR) { args ->
                updateIfCurrent(created, SocketState.Failed(classify(args.firstOrNull())))
            }
            created.on(Socket.EVENT_DISCONNECT) {
                updateIfCurrent(created, SocketState.Failed(SocketFailure.CONNECTION_LOST))
            }
            created.on(EVENT_COMMAND) { args ->
                parseCommand(args.firstOrNull())?.let { _commands.tryEmit(it) }
            }
            socket = created
            created.connect()
        }
    }

    override fun disconnect() {
        synchronized(lock) {
            closeLocked()
            _state.value = SocketState.Idle
        }
    }

    override suspend fun answer(commandId: Long, answer: CommandAnswer): SocketAnswerResult? {
        val current = synchronized(lock) { socket }?.takeIf { it.connected() } ?: return null
        val payload = try {
            JSONObject(json.encodeToString(answer.toDto(commandId)))
        } catch (_: JSONException) {
            return null
        }
        return withTimeoutOrNull(ACK_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                current.emit(EVENT_ANSWER, arrayOf<Any>(payload), Ack { args ->
                    // Si ya venció el tiempo, el resultado se descarta: se contestó por HTTP.
                    if (continuation.isActive) continuation.resume(parseAck(args.firstOrNull()))
                })
            }
        }
    }

    private fun updateIfCurrent(source: Socket, newState: SocketState) {
        synchronized(lock) {
            if (socket === source) _state.value = newState
        }
    }

    private fun closeLocked() {
        socket?.let {
            it.off()
            it.close()
        }
        socket = null
    }

    /**
     * El rechazo del middleware llega como `{ "message": "Sesión inválida" }`; un fallo de red, como excepción del
     * transporte.
     */
    private fun classify(error: Any?): SocketFailure {
        val message = (error as? JSONObject)?.optString("message") ?: return SocketFailure.CONNECTION_LOST
        return if (message == SESSION_REJECTED_MESSAGE) SocketFailure.SESSION_REJECTED else SocketFailure.SERVER_ERROR
    }

    private fun parseCommand(raw: Any?): RemoteCommand? {
        if (raw !is JSONObject) return null
        return try {
            RemoteCommandParser.parse(json.parseToJsonElement(raw.toString()), json)
        } catch (_: SerializationException) {
            null
        }
    }

    private fun parseAck(raw: Any?): SocketAnswerResult {
        val ack = (raw as? JSONObject)?.let {
            try {
                json.decodeFromString<CommandAnswerResponseDto>(it.toString())
            } catch (_: IllegalArgumentException) {
                null
            }
        } ?: return SocketAnswerResult.FAILED
        if (ack.ok == true) return SocketAnswerResult.ACCEPTED
        return when (ApiErrorCode.fromWire(ack.code)) {
            ApiErrorCode.COMMAND_UNAVAILABLE -> SocketAnswerResult.UNAVAILABLE
            ApiErrorCode.INVALID_DATA -> SocketAnswerResult.REJECTED
            else -> {
                Log.w(TAG, "Ack del socket sin éxito: ${ack.code}")
                SocketAnswerResult.FAILED
            }
        }
    }

    /** Socket.IO toma la ruta de la URI como namespace: se conecta al origen y la ruta base va en `path`. */
    private data class SocketTarget(val origin: URI, val path: String) {
        companion object {
            fun from(baseUrl: String): SocketTarget? {
                val url = ServerUrl.parse(baseUrl) ?: return null
                return SocketTarget(
                    origin = URI(url.scheme, null, url.host, url.port, null, null, null),
                    path = url.encodedPath.removeSuffix("/") + "/socket.io",
                )
            }
        }
    }

    private companion object {
        const val TAG = "CommandSocket"
        const val EVENT_COMMAND = "comando"
        const val EVENT_ANSWER = "comando_respuesta"
        const val AUTH_TOKEN = "token"
        const val SESSION_REJECTED_MESSAGE = "Sesión inválida"
        const val CONNECT_TIMEOUT_MS = 20_000L
        const val ACK_TIMEOUT_MS = 5_000L
        const val COMMAND_BUFFER = 16
    }
}
