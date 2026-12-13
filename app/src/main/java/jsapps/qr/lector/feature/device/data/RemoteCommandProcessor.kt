package jsapps.qr.lector.feature.device.data

import android.util.Log
import jsapps.qr.lector.core.commands.RemoteCommand
import jsapps.qr.lector.core.commands.RemoteCommandSink
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.ApplicationScope
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.feature.device.data.socket.CommandSocket
import jsapps.qr.lector.feature.device.domain.CommandDeduplicator
import jsapps.qr.lector.feature.device.domain.DeviceReports
import jsapps.qr.lector.feature.device.domain.DeviceRepository
import jsapps.qr.lector.feature.device.domain.LocationSharingPolicy
import jsapps.qr.lector.feature.device.domain.PingLocationProvider
import jsapps.qr.lector.feature.device.domain.SocketAnswerResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import java.time.Clock
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Procesamiento común a todos los canales (§8): deduplicar por id, ignorar tipos desconocidos, obtener ubicación fresca
 * (solo con un viaje iniciado, ver [LocationSharingPolicy]) y contestar por socket si está conectado o por HTTP si no.
 */
@Singleton
class RemoteCommandProcessor @Inject constructor(
    private val repository: DeviceRepository,
    private val socket: CommandSocket,
    private val locationProvider: PingLocationProvider,
    private val locationSharing: LocationSharingPolicy,
    private val reports: DeviceReports,
    @param:ApplicationScope private val scope: CoroutineScope,
    clock: Clock,
) : RemoteCommandSink {

    private val deduplicator = CommandDeduplicator(clock)
    private val running = ConcurrentHashMap<Long, Job>()

    override fun submit(commands: List<RemoteCommand>) {
        commands.forEach { command ->
            if (!command.isPing) {
                deduplicator.ignore(command.id)
                return@forEach
            }
            if (!deduplicator.tryStart(command.id)) return@forEach
            // LAZY: se registra antes de arrancar para que awaitIdle lo vea y el finally no corra antes del registro.
            val job = scope.launch(start = CoroutineStart.LAZY) {
                var resolved = false
                try {
                    resolved = answerPing(command.id)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "No se pudo contestar el comando ${command.id}: ${e::class.simpleName}")
                } finally {
                    deduplicator.finish(command.id, resolved)
                    running.remove(command.id)
                }
            }
            running[command.id] = job
            job.start()
        }
    }

    /** `GET /app/comandos`: al abrir la app (§8). @return false si no se pudo consultar. */
    suspend fun pollPending(): Boolean = when (val result = repository.fetchCommands()) {
        is AppResult.Success -> {
            submit(result.data)
            true
        }
        is AppResult.Failure -> false
    }

    /** Para el trabajo en segundo plano: que el proceso no se quede sin trabajo activo a media respuesta. */
    suspend fun awaitIdle() {
        running.values.toList().joinAll()
    }

    /** @return true si el comando quedó resuelto (no hay que reintentarlo). */
    private suspend fun answerPing(commandId: Long): Boolean {
        val location = if (locationSharing.canShareLocation()) locationProvider.current() else null
        val answer = reports.commandAnswer(location)
        when (socket.answer(commandId, answer)) {
            SocketAnswerResult.ACCEPTED, SocketAnswerResult.UNAVAILABLE, SocketAnswerResult.REJECTED -> return true
            SocketAnswerResult.FAILED, null -> Unit
        }
        return when (val result = repository.answerCommand(commandId, answer)) {
            is AppResult.Success -> true
            // 404 COMANDO_NO_DISPONIBLE (ya respondido o expirado), 400 o 401: repetirlo no cambia nada.
            is AppResult.Failure -> (result.error as? DataError.Server)?.httpStatus in 400..499
        }
    }

    private companion object {
        const val TAG = "RemoteCommands"
    }
}
