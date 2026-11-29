package jsapps.qr.lector.feature.trips.data

import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.core.common.ServerTime
import jsapps.qr.lector.core.database.dao.PendingActionDao
import jsapps.qr.lector.core.database.dao.TripDao
import jsapps.qr.lector.core.database.dbCall
import jsapps.qr.lector.core.network.ApiCaller
import jsapps.qr.lector.core.session.SessionManager
import jsapps.qr.lector.feature.trips.data.mapper.toDomain
import jsapps.qr.lector.feature.trips.data.mapper.toEntity
import jsapps.qr.lector.feature.trips.data.mapper.toStopEntities
import jsapps.qr.lector.feature.trips.data.remote.TripsApi
import jsapps.qr.lector.feature.trips.domain.PendingTripAction
import jsapps.qr.lector.feature.trips.domain.Trip
import jsapps.qr.lector.feature.trips.domain.TripCommand
import jsapps.qr.lector.feature.trips.domain.TripDateRange
import jsapps.qr.lector.feature.trips.domain.TripDay
import jsapps.qr.lector.feature.trips.domain.TripOverlay
import jsapps.qr.lector.feature.trips.domain.TripRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeParseException
import javax.inject.Inject
import javax.inject.Singleton

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class TripRepositoryImpl @Inject constructor(
    private val api: TripsApi,
    private val apiCaller: ApiCaller,
    private val tripDao: TripDao,
    private val pendingActionDao: PendingActionDao,
    private val sessionManager: SessionManager,
    private val json: Json,
    private val clock: Clock,
) : TripRepository {

    /** Solo la cola del operador con sesión: tras un 401 y otro login, lo del anterior no se mezcla. */
    private val operatorActions: Flow<List<PendingTripAction>> = sessionManager.currentOperatorId.flatMapLatest { operatorId ->
        if (operatorId == null) flowOf(emptyList())
        else pendingActionDao.observeForOperator(operatorId).map { rows -> rows.mapNotNull { it.toDomain() } }
    }

    override fun observeDay(date: LocalDate): Flow<TripDay> {
        val key = date.toString()
        return combine(tripDao.observeDay(key), tripDao.observeFetchedAt(key), operatorActions) { rows, fetchedAt, actions ->
            TripDay(
                date = date,
                trips = rows.mapNotNull { it.toDomain(json) }.map { TripOverlay.apply(it, actions) },
                fetchedAt = fetchedAt?.let(Instant::ofEpochMilli),
            )
        }.distinctUntilChanged()
    }

    override fun observeTrip(tripId: Long): Flow<Trip?> =
        combine(tripDao.observeTrip(tripId), operatorActions) { row, actions ->
            row?.toDomain(json)?.let { TripOverlay.apply(it, actions) }
        }.distinctUntilChanged()

    /**
     * Enciende y apaga el servicio de ubicación: viaje y cola salen de una misma lectura para que no "parpadee" al
     * enviarse una acción (un falso activo entre "Finalizar" y la recarga cerraba la app por el Foreground Service).
     */
    override fun observeActiveTrips(): Flow<List<Trip>> = sessionManager.currentOperatorId.flatMapLatest { operatorId ->
        if (operatorId == null) {
            flowOf(emptyList<Trip>())
        } else {
            tripDao.observeOpenTripsWithActions().map { rows ->
                rows.mapNotNull { row ->
                    val actions = row.actions.filter { it.operatorId == operatorId }.mapNotNull { it.toDomain() }
                    row.withStops().toDomain(json)?.let { TripOverlay.apply(it, actions) }
                }.filter { it.status.isActive }
            }
        }
    }.distinctUntilChanged()

    override suspend fun refreshDay(date: LocalDate): AppResult<Unit> {
        val response = when (val result = apiCaller.call { api.trips(date.toString()) }) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.data.distinctBy { it.id }
        }
        return dbCall {
            val now = clock.millis()
            tripDao.replaceDay(
                date = date.toString(),
                fetchedAt = now,
                trips = response.map { it.toEntity(now, json) },
                stops = response.flatMap { it.toStopEntities() },
            )
            val range = TripDateRange(ServerTime.today(clock))
            tripDao.pruneOutside(
                from = range.first.minusDays(TripDateRange.CACHE_MARGIN_DAYS).toString(),
                to = range.last.plusDays(TripDateRange.CACHE_MARGIN_DAYS).toString(),
            )
        }
    }

    override suspend fun refreshTrip(tripId: Long): AppResult<Unit> {
        val date = when (val result = dbCall { tripDao.getTripDate(tripId) }) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.data?.toLocalDateOrNull() ?: return AppResult.Success(Unit)
        }
        return refreshDay(date)
    }

    override suspend fun submit(tripId: Long, command: TripCommand, eventAt: Instant): AppResult<Unit> {
        val operatorId = sessionManager.currentSession()?.operator?.id ?: return AppResult.Failure(DataError.Unexpected)
        return dbCall {
            pendingActionDao.insert(command.toEntity(operatorId, tripId, eventAt = eventAt, createdAt = clock.millis(), json = json))
            Unit
        }
    }

    override fun observeRejectedActions(tripId: Long): Flow<List<PendingTripAction>> =
        operatorActions.map { actions ->
            actions.filter { it.tripId == tripId && it.state == PendingTripAction.State.REJECTED }
        }.distinctUntilChanged()

    override suspend fun dismissRejectedAction(actionId: Long) {
        dbCall { pendingActionDao.deleteRejected(actionId) }
    }

    override fun observePendingActionCount(): Flow<Int> = sessionManager.currentOperatorId.flatMapLatest { operatorId ->
        if (operatorId == null) flowOf(0) else pendingActionDao.observePendingCount(operatorId)
    }.distinctUntilChanged()

    private fun String.toLocalDateOrNull(): LocalDate? = try {
        LocalDate.parse(this)
    } catch (_: DateTimeParseException) {
        null
    }
}
