package jsapps.qr.lector.testing

import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.feature.trips.domain.PendingTripAction
import jsapps.qr.lector.feature.trips.domain.Trip
import jsapps.qr.lector.feature.trips.domain.TripCommand
import jsapps.qr.lector.feature.trips.domain.TripDay
import jsapps.qr.lector.feature.trips.domain.TripRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate

class FakeTripRepository : TripRepository {

    data class Submitted(val tripId: Long, val command: TripCommand, val eventAt: Instant)

    val days = MutableStateFlow<Map<LocalDate, TripDay>>(emptyMap())
    val rejected = MutableStateFlow<List<PendingTripAction>>(emptyList())
    val refreshedDays = mutableListOf<LocalDate>()
    val refreshedTrips = mutableListOf<Long>()
    val submitted = mutableListOf<Submitted>()
    val dismissed = mutableListOf<Long>()
    var nextRefreshResult: AppResult<Unit> = AppResult.Success(Unit)
    var nextSubmitResult: AppResult<Unit> = AppResult.Success(Unit)

    /** Si no es null, las descargas esperan a que se complete: sirve para revisar el estado "descargando". */
    var refreshGate: CompletableDeferred<Unit>? = null

    fun put(day: TripDay) {
        days.value = days.value + (day.date to day)
    }

    override fun observeDay(date: LocalDate): Flow<TripDay> =
        days.map { it[date] ?: TripDay(date = date, trips = emptyList(), fetchedAt = null) }

    override fun observeTrip(tripId: Long): Flow<Trip?> =
        days.map { all -> all.values.flatMap { it.trips }.firstOrNull { it.id == tripId } }

    override fun observeActiveTrips(): Flow<List<Trip>> =
        days.map { all -> all.values.flatMap { it.trips }.filter { it.status.isActive }.distinctBy { it.id } }

    override suspend fun refreshDay(date: LocalDate): AppResult<Unit> {
        refreshedDays += date
        refreshGate?.await()
        return nextRefreshResult
    }

    override suspend fun refreshTrip(tripId: Long): AppResult<Unit> {
        refreshedTrips += tripId
        refreshGate?.await()
        return nextRefreshResult
    }

    override suspend fun submit(tripId: Long, command: TripCommand, eventAt: Instant): AppResult<Unit> {
        submitted += Submitted(tripId, command, eventAt)
        return nextSubmitResult
    }

    override fun observeRejectedActions(tripId: Long): Flow<List<PendingTripAction>> =
        rejected.map { list -> list.filter { it.tripId == tripId } }

    override suspend fun dismissRejectedAction(actionId: Long) {
        dismissed += actionId
        rejected.value = rejected.value.filterNot { it.id == actionId }
    }

    val pendingActionCount = MutableStateFlow(0)

    override fun observePendingActionCount(): Flow<Int> = pendingActionCount
}
