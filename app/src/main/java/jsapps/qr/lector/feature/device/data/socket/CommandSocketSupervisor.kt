package jsapps.qr.lector.feature.device.data.socket

import android.util.Log
import jsapps.qr.lector.core.commands.RemoteCommandSink
import jsapps.qr.lector.core.device.NetworkChanges
import jsapps.qr.lector.feature.device.data.RemoteCommandProcessor
import jsapps.qr.lector.feature.device.domain.SocketBackoff
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.random.Random
import kotlin.time.Duration

/**
 * Mantiene el socket mientras corre el servicio de ubicación (§8): reconexión exponencial 2 s → 60 s con jitter,
 * reconexión inmediata al cambiar de red y, con "Sesión inválida", ningún reintento hasta un nuevo login.
 */
class CommandSocketSupervisor @Inject constructor(
    private val socket: CommandSocket,
    private val endpointProvider: SocketEndpointProvider,
    private val networkChanges: NetworkChanges,
    private val commandSink: RemoteCommandSink,
    private val commandProcessor: RemoteCommandProcessor,
) {
    private sealed interface Event {
        data class Failed(val reason: SocketFailure) : Event
        data object NetworkChanged : Event
    }

    /** Corre hasta que lo cancelan (el servicio se detiene) o el servidor rechaza la sesión. */
    suspend fun run(random: Random = Random): Unit = coroutineScope {
        val forwarding = launch { socket.commands.collect { commandSink.submit(listOf(it)) } }
        try {
            var attempt = 0
            while (true) {
                val endpoint = endpointProvider.current() ?: return@coroutineScope
                socket.connect(endpoint.baseUrl, endpoint.token)
                val event = merge(
                    socket.state
                        .onEach { if (it == SocketState.Connected) attempt = 0 }
                        .filterIsInstance<SocketState.Failed>()
                        .map { Event.Failed(it.reason) },
                    networkChanges.events().map { Event.NetworkChanged },
                ).first()
                socket.disconnect()

                when (event) {
                    Event.NetworkChanged -> attempt = 0
                    is Event.Failed -> {
                        if (event.reason == SocketFailure.SESSION_REJECTED) {
                            Log.w(TAG, "El servidor rechazó la sesión en el socket; se valida por HTTP")
                            // Si el token ya no sirve, el 401 de esta consulta cierra la sesión y lleva al login.
                            commandProcessor.pollPending()
                            return@coroutineScope
                        }
                        waitBeforeRetry(SocketBackoff.delayFor(attempt++, random))
                    }
                }
            }
        } finally {
            forwarding.cancel()
            socket.disconnect()
        }
    }

    /** El cambio de red corta la espera: con red nueva conviene intentar ya. */
    private suspend fun waitBeforeRetry(backoff: Duration) {
        withTimeoutOrNull(backoff) { networkChanges.events().first() }
    }

    private companion object {
        const val TAG = "CommandSocket"
    }
}
