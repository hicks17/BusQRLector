package jsapps.qr.lector.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import jsapps.qr.lector.core.sync.SyncOutcome
import jsapps.qr.lector.feature.device.data.HeartbeatSender
import jsapps.qr.lector.feature.device.data.RemoteCommandProcessor
import kotlinx.coroutines.CancellationException

/** Vacía las colas de acciones y de puntos cuando hay red, aunque la app esté cerrada, y manda el latido si toca. */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val engine: SyncEngine,
    private val scheduler: SyncScheduler,
    private val heartbeatSender: HeartbeatSender,
    private val commandProcessor: RemoteCommandProcessor,
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result = try {
        val outcome = engine.drainAll()
        if (outcome is SyncOutcome.RetryLater) scheduler.scheduleRetry(outcome.attempts)
        // Fuera de turno es el latido opcional cada 15 min (§6.1); con el servicio activo casi nunca toca.
        heartbeatSender.sendIfDue()
        commandProcessor.awaitIdle()
        Result.success()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        Result.retry()
    }
}
