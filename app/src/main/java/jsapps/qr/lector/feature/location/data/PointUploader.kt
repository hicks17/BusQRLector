package jsapps.qr.lector.feature.location.data

import android.database.SQLException
import android.util.Log
import jsapps.qr.lector.core.commands.RemoteCommandParser
import jsapps.qr.lector.core.commands.RemoteCommandSink
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.core.common.ServerTime
import jsapps.qr.lector.core.database.dao.LocationPointDao
import jsapps.qr.lector.core.database.entity.LocationPointEntity
import jsapps.qr.lector.core.network.ApiCaller
import jsapps.qr.lector.core.session.SessionManager
import jsapps.qr.lector.core.session.TrackingConfig
import jsapps.qr.lector.feature.location.data.remote.PositionsApi
import jsapps.qr.lector.feature.location.data.remote.dto.PositionDto
import jsapps.qr.lector.feature.location.data.remote.dto.PositionsRequestDto
import jsapps.qr.lector.core.sync.SyncOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Vacía `location_points` por lotes de hasta `config.lote_maximo`, los más viejos primero (§6.2 y §3.12). Los comandos
 * que trae cada respuesta se pasan a [RemoteCommandSink] sin esperar a que se contesten.
 */
@Singleton
class PointUploader @Inject constructor(
    private val dao: LocationPointDao,
    private val api: PositionsApi,
    private val apiCaller: ApiCaller,
    private val sessionManager: SessionManager,
    private val statusStore: TrackingStatusStore,
    private val clock: Clock,
    private val commandSink: RemoteCommandSink,
    private val json: Json,
) {
    private val mutex = Mutex()

    /** Fallos seguidos, para el backoff. Vive en memoria: tras reiniciar el proceso vuelve a empezar en 30 s. */
    private var consecutiveFailures = 0

    private enum class BatchResult { DONE, RETRY, PAUSE }

    suspend fun drain(): SyncOutcome = mutex.withLock {
        val session = sessionManager.currentSession() ?: return@withLock SyncOutcome.Paused
        val batchSize = session.config.batchSize()
        while (true) {
            val batch = storage { dao.oldest(session.operator.id, batchSize) } ?: break
            if (batch.isEmpty()) break
            when (upload(batch)) {
                BatchResult.DONE -> Unit
                BatchResult.PAUSE -> return@withLock SyncOutcome.Paused
                BatchResult.RETRY -> {
                    consecutiveFailures++
                    statusStore.uploadFailed()
                    return@withLock SyncOutcome.RetryLater(consecutiveFailures)
                }
            }
        }
        consecutiveFailures = 0
        SyncOutcome.Done
    }

    private suspend fun upload(batch: List<LocationPointEntity>): BatchResult {
        val result = apiCaller.call { api.send(PositionsRequestDto(batch.map { it.toDto() })) }
        return when (result) {
            is AppResult.Success -> {
                // Con 200 se borran todos, incluidos los que el servidor descartó (§3.12).
                if (!delete(batch)) return BatchResult.RETRY
                statusStore.uploadSucceeded(Instant.ofEpochMilli(clock.millis()))
                val commands = RemoteCommandParser.parseList(result.data.commands, json)
                if (commands.isNotEmpty()) commandSink.submit(commands)
                BatchResult.DONE
            }
            is AppResult.Failure -> onFailure(batch, result.error)
        }
    }

    private suspend fun onFailure(batch: List<LocationPointEntity>, error: DataError): BatchResult {
        val server = error as? DataError.Server
        return when {
            error == DataError.NoConnection || error == DataError.Timeout -> BatchResult.RETRY
            server == null -> BatchResult.RETRY
            server.httpStatus == 401 -> BatchResult.PAUSE
            server.httpStatus == 413 && batch.size > 1 -> {
                // "Con 413 dividir el lote": las dos mitades se mandan por separado.
                val half = batch.size / 2
                val first = upload(batch.subList(0, half))
                if (first != BatchResult.DONE) first else upload(batch.subList(half, batch.size))
            }
            server.httpStatus >= 500 || server.httpStatus == 408 || server.httpStatus == 429 -> BatchResult.RETRY
            else -> {
                // 400 (y cualquier otro 4xx): reenviar el mismo lote fallaría igual. Se borra y se registra (§6.2).
                Log.w(TAG, "Lote de ${batch.size} puntos rechazado: HTTP ${server.httpStatus} ${server.rawCode}")
                if (delete(batch)) BatchResult.DONE else BatchResult.RETRY
            }
        }
    }

    private suspend fun delete(batch: List<LocationPointEntity>): Boolean =
        storage { dao.delete(batch.map { it.id }); true } ?: false

    private fun LocationPointEntity.toDto() = PositionDto(
        lat = lat,
        lng = lng,
        speedKmh = speedKmh,
        bearing = bearing,
        accuracyMeters = accuracyMeters,
        battery = battery,
        date = ServerTime.format(Instant.ofEpochMilli(recordedAt)),
    )

    private fun TrackingConfig.batchSize(): Int = maxBatchSize.coerceIn(1, SERVER_MAX_BATCH)

    private suspend fun <T> storage(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: SQLException) {
        null
    } catch (_: IllegalStateException) {
        null
    }

    private companion object {
        const val TAG = "PointUploader"
        const val SERVER_MAX_BATCH = 500
    }
}
