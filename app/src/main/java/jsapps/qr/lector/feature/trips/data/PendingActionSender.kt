package jsapps.qr.lector.feature.trips.data

import android.database.SQLException
import androidx.room.withTransaction
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.core.common.ServerTime
import jsapps.qr.lector.core.database.AppDatabase
import jsapps.qr.lector.core.database.dao.PendingActionDao
import jsapps.qr.lector.core.database.dao.TripDao
import jsapps.qr.lector.core.database.entity.PendingActionEntity
import jsapps.qr.lector.core.network.ApiCaller
import jsapps.qr.lector.core.session.SessionManager
import jsapps.qr.lector.core.sync.SyncOutcome
import jsapps.qr.lector.feature.trips.data.remote.TripActionsApi
import jsapps.qr.lector.feature.trips.domain.PendingTripAction
import jsapps.qr.lector.feature.trips.domain.TripRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.time.Clock
import java.time.Instant
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Vacía `pending_actions` (APP-OPERADOR-NATIVA.md §9). FIFO por viaje: si la acción más vieja de un viaje no se pudo
 * enviar, las siguientes de ese viaje esperan (el servidor rechazaría "iniciar" antes de "confirmar").
 *
 * Notas e incidencias no son idempotentes: se borran de la cola al recibir 201. Si el servidor la guardó pero la
 * respuesta se perdió (timeout), el reintento la duplica; se prefiere eso a perderla, porque la API no tiene llave de
 * idempotencia.
 */
@Singleton
class PendingActionSender @Inject constructor(
    private val db: AppDatabase,
    private val pendingActionDao: PendingActionDao,
    private val tripDao: TripDao,
    private val api: TripActionsApi,
    private val apiCaller: ApiCaller,
    private val sessionManager: SessionManager,
    private val tripRepository: TripRepository,
    private val json: Json,
    private val clock: Clock,
) {

    // Lo llaman a la vez la UI (al tocar) y WorkManager: nunca dos envíos de la misma acción en paralelo.
    private val mutex = Mutex()

    suspend fun drain(): SyncOutcome = mutex.withLock {
        val operatorId = sessionManager.currentSession()?.operator?.id ?: return@withLock SyncOutcome.Paused
        storage {
            pendingActionDao.expireOlderThan(operatorId, clock.millis() - MAX_AGE_MS, PendingTripAction.EXPIRED_CODE)
        }

        val blockedTrips = mutableSetOf<Long>()
        val touchedTrips = linkedSetOf<Long>()
        var pendingRetry = false
        var paused = false

        while (true) {
            val action = storage { pendingActionDao.nextPending(operatorId, blockedTrips.toList()) } ?: break
            // Si Room no deja sacar la acción de "pendiente", el viaje se bloquea en esta pasada para no repetirla en ciclo.
            val body = action.parsedBody()
            if (body == null) {
                if (!persisted { pendingActionDao.markRejected(action.id, INVALID_BODY_CODE, null) }) blockedTrips += action.tripId
                continue
            }
            when (val result = apiCaller.call { send(action, body) }) {
                is AppResult.Success -> {
                    if (!persisted { applySent(action) }) blockedTrips += action.tripId
                    // Una nota o incidencia no cambia el viaje: no hace falta recargarlo.
                    if (action.changesStatus) touchedTrips += action.tripId
                }
                is AppResult.Failure -> when (val disposition = result.error.disposition()) {
                    Disposition.Reject -> {
                        val server = result.error as? DataError.Server
                        if (!persisted { pendingActionDao.markRejected(action.id, server?.rawCode, server?.message) }) {
                            blockedTrips += action.tripId
                        }
                        touchedTrips += action.tripId
                    }
                    is Disposition.Retry -> {
                        storage { pendingActionDao.recordFailure(action.id, result.error.code(), null) }
                        blockedTrips += action.tripId
                        pendingRetry = true
                        if (disposition.stopAll) break
                    }
                    Disposition.Pause -> {
                        paused = true
                        break
                    }
                }
            }
        }

        // Con 409/403/404 el estado del servidor manda; con éxito trae las horas reales (p. ej. ya_registrado).
        if (!paused) touchedTrips.forEach { tripRepository.refreshTrip(it) }

        when {
            paused -> SyncOutcome.Paused
            pendingRetry -> SyncOutcome.RetryLater(storage { pendingActionDao.maxPendingAttempts(operatorId) } ?: 1)
            else -> SyncOutcome.Done
        }
    }

    private suspend fun send(action: PendingActionEntity, body: JsonObject) {
        when (action.type) {
            PendingActionEntity.TYPE_CONFIRM -> api.confirm(action.tripId, body)
            PendingActionEntity.TYPE_START_ROUTE -> api.startRoute(action.tripId, body)
            PendingActionEntity.TYPE_ARRIVE_STOP -> api.arriveAtStop(action.tripId, requireNotNull(action.stopId), body)
            PendingActionEntity.TYPE_FINISH -> api.finish(action.tripId, body)
            PendingActionEntity.TYPE_NOTE -> api.addNote(action.tripId, body)
            PendingActionEntity.TYPE_INCIDENT -> api.reportIncident(action.tripId, body)
            else -> error("Tipo de acción desconocido: ${action.type}")
        }
    }

    /** Borra la acción y adelanta la caché en la misma transacción: la UI no ve el estatus anterior entre medio. */
    private suspend fun applySent(action: PendingActionEntity) = db.withTransaction {
        pendingActionDao.delete(action.id)
        val at = ServerTime.formatLocal(Instant.ofEpochMilli(action.eventAt))
        when (action.type) {
            PendingActionEntity.TYPE_CONFIRM -> tripDao.markConfirmed(action.tripId, at)
            PendingActionEntity.TYPE_START_ROUTE -> tripDao.markRouteStarted(action.tripId, at)
            PendingActionEntity.TYPE_ARRIVE_STOP -> {
                action.stopId?.let { tripDao.markStopArrived(action.tripId, it, at) }
                tripDao.markFirstStopReached(action.tripId, at)
            }
            PendingActionEntity.TYPE_FINISH -> tripDao.markFinished(action.tripId, at, action.passengers, action.km)
        }
    }

    private val PendingActionEntity.changesStatus: Boolean
        get() = type != PendingActionEntity.TYPE_NOTE && type != PendingActionEntity.TYPE_INCIDENT

    private fun PendingActionEntity.parsedBody(): JsonObject? = try {
        json.parseToJsonElement(bodyJson).jsonObject
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private sealed interface Disposition {
        data object Reject : Disposition
        data class Retry(val stopAll: Boolean) : Disposition
        data object Pause : Disposition
    }

    private fun DataError.disposition(): Disposition = when (this) {
        // Sin red o servidor que no contesta: no tiene caso intentar los demás viajes en esta pasada.
        DataError.NoConnection, DataError.Timeout -> Disposition.Retry(stopAll = true)
        is DataError.Server -> when {
            httpStatus == 401 -> Disposition.Pause
            httpStatus >= 500 || httpStatus == 408 || httpStatus == 429 -> Disposition.Retry(stopAll = false)
            else -> Disposition.Reject
        }
        DataError.InvalidResponse, DataError.Storage, DataError.Unexpected -> Disposition.Retry(stopAll = false)
    }

    private fun DataError.code(): String = when (this) {
        DataError.NoConnection -> "SIN_RED"
        DataError.Timeout -> "TIMEOUT"
        is DataError.Server -> rawCode ?: "HTTP_$httpStatus"
        DataError.InvalidResponse -> "RESPUESTA_INVALIDA"
        DataError.Storage -> "ALMACENAMIENTO"
        DataError.Unexpected -> "INESPERADO"
    }

    private suspend fun persisted(block: suspend () -> Unit): Boolean = storage { block(); true } ?: false

    private suspend fun <T> storage(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: SQLException) {
        null
    } catch (_: IllegalStateException) {
        null
    }

    companion object {
        /** "sin límite de intentos mientras el dato tenga < 7 días" (APP-OPERADOR-NATIVA.md §9). */
        val MAX_AGE_MS: Long = TimeUnit.DAYS.toMillis(7)
        const val INVALID_BODY_CODE = "CUERPO_INVALIDO"
    }
}
