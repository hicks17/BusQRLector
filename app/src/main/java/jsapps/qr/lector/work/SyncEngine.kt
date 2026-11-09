package jsapps.qr.lector.work

import jsapps.qr.lector.core.sync.SyncOutcome
import jsapps.qr.lector.feature.location.data.PointUploader
import jsapps.qr.lector.feature.trips.data.PendingActionSender
import javax.inject.Inject
import javax.inject.Singleton

/** "Al volver la red: vaciar acciones, luego puntos…" (§9). El latido va después, en [SyncTriggers] y [SyncWorker]. */
@Singleton
class SyncEngine @Inject constructor(
    private val actions: PendingActionSender,
    private val points: PointUploader,
) {
    suspend fun drainAll(): SyncOutcome {
        val actionsOutcome = actions.drain()
        if (actionsOutcome == SyncOutcome.Paused) return SyncOutcome.Paused
        val pointsOutcome = points.drain()
        if (pointsOutcome == SyncOutcome.Paused) return SyncOutcome.Paused
        val attempts = listOfNotNull(
            (actionsOutcome as? SyncOutcome.RetryLater)?.attempts,
            (pointsOutcome as? SyncOutcome.RetryLater)?.attempts,
        ).maxOrNull()
        return attempts?.let(SyncOutcome::RetryLater) ?: SyncOutcome.Done
    }
}
