package jsapps.qr.lector.feature.device.data.socket

import jsapps.qr.lector.core.commands.RemoteCommand
import jsapps.qr.lector.feature.device.domain.CommandAnswer
import jsapps.qr.lector.feature.device.domain.SocketAnswerResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Canal opcional Socket.IO del celular (APP-OPERADOR-API.md §5): recibe `comando` y contesta `comando_respuesta` con ack.
 * No reconecta solo; de eso se encarga [CommandSocketSupervisor].
 */
interface CommandSocket {
    val state: StateFlow<SocketState>
    val commands: Flow<RemoteCommand>

    /** Cierra la conexión anterior, si la hay, y abre otra. El estado pasa a Connecting antes de volver. */
    fun connect(baseUrl: String, token: String)

    fun disconnect()

    /** null si no hay conexión o el ack no llegó a tiempo: entonces se contesta por HTTP. */
    suspend fun answer(commandId: Long, answer: CommandAnswer): SocketAnswerResult?
}

sealed interface SocketState {
    data object Idle : SocketState
    data object Connecting : SocketState
    data object Connected : SocketState
    data class Failed(val reason: SocketFailure) : SocketState
}

enum class SocketFailure {
    /** `connect_error` "Sesión inválida": no reintentar hasta un nuevo login. */
    SESSION_REJECTED,

    /** `connect_error` "No se pudo validar la sesión" u otro rechazo temporal del servidor. */
    SERVER_ERROR,

    /** Sin red, servidor caído o conexión cortada. */
    CONNECTION_LOST,
}
