package jsapps.qr.lector.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import jsapps.qr.lector.core.common.ApplicationScope
import jsapps.qr.lector.core.sync.SyncOutcome
import jsapps.qr.lector.feature.trips.domain.TripSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.ZERO

/**
 * Intento inmediato en el proceso (la acción se siente instantánea con red) y, si falla, un trabajo único de WorkManager
 * con red como requisito y el retraso de [SyncBackoff], que sobrevive a que cierren la app. Durante un viaje, el servicio
 * de ubicación llama [flushNow] cada `intervalo_envio_s`.
 */
@Singleton
class SyncScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:ApplicationScope private val scope: CoroutineScope,
    private val engine: SyncEngine,
) : TripSync {

    private val workManager: WorkManager get() = WorkManager.getInstance(context)

    override fun requestSync() {
        scope.launch { flushNow() }
    }

    override suspend fun flushNow() {
        val outcome = engine.drainAll()
        if (outcome is SyncOutcome.RetryLater) scheduleRetry(outcome.attempts)
    }

    /**
     * Respaldo cada 15 min (§6.2) por si el servicio murió con datos en cola y ningún otro disparador corrió.
     * KEEP: no reinicia el periodo cada vez que se llama.
     */
    fun ensurePeriodic() {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(PERIODIC_MINUTES, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        workManager.enqueueUniquePeriodicWork(PERIODIC_WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    suspend fun scheduleRetry(failedAttempts: Int) = enqueue(SyncBackoff.delayFor(failedAttempts))

    fun cancel() {
        workManager.cancelUniqueWork(WORK_NAME)
        workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
    }

    private suspend fun enqueue(delay: Duration = ZERO) {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInitialDelay(delay.inWholeMilliseconds, TimeUnit.MILLISECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, SyncBackoff.INITIAL.inWholeMilliseconds, TimeUnit.MILLISECONDS)
            .addTag(WORK_NAME)
            .build()
        // Si el worker está corriendo (se reprograma a sí mismo) se encadena detrás; REPLACE lo cancelaría a medio envío.
        val running = workManager.getWorkInfosForUniqueWorkFlow(WORK_NAME).first().any { it.state == WorkInfo.State.RUNNING }
        workManager.enqueueUniqueWork(
            WORK_NAME,
            if (running) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    companion object {
        const val WORK_NAME = "sync-pending-data"
        const val PERIODIC_WORK_NAME = "sync-pending-data-periodic"
        private const val PERIODIC_MINUTES = 15L
    }
}
