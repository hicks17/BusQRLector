package jsapps.qr.lector.feature.trips.data

import android.app.Application
import jsapps.qr.lector.core.common.ApiErrorCode
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.core.database.AppDatabase
import jsapps.qr.lector.core.network.NetworkJson
import jsapps.qr.lector.core.session.SessionEndReason
import jsapps.qr.lector.feature.trips.data.mapper.toEntity
import jsapps.qr.lector.feature.trips.data.remote.TripsApi
import jsapps.qr.lector.feature.trips.domain.PendingTripAction
import jsapps.qr.lector.feature.trips.domain.TripCommand
import jsapps.qr.lector.feature.trips.domain.TripStatus
import jsapps.qr.lector.testing.MutableClock
import jsapps.qr.lector.testing.TripFixtures
import jsapps.qr.lector.testing.inMemoryDatabase
import jsapps.qr.lector.testing.jsonResponse
import jsapps.qr.lector.testing.retrofit
import jsapps.qr.lector.testing.TestEnvironment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class TripRepositoryImplTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var server: MockWebServer
    private lateinit var db: AppDatabase
    private lateinit var repository: TripRepositoryImpl
    private lateinit var env: TestEnvironment

    // 2026-11-04 10:00 en Monterrey
    private val clock = MutableClock(Instant.parse("2026-11-04T16:00:00Z"))
    private val today = LocalDate.of(2026, 11, 4)
    private val yesterday = today.minusDays(1)

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
        db = inMemoryDatabase()
        env = TestEnvironment(scope, tmp.root)
        runBlocking { env.login() }
        repository = TripRepositoryImpl(
            api = server.retrofit().create(TripsApi::class.java),
            apiCaller = env.apiCaller,
            tripDao = db.tripDao(),
            pendingActionDao = db.pendingActionDao(),
            sessionManager = env.sessionManager,
            json = NetworkJson,
            clock = clock,
        )
    }

    @After
    fun tearDown() {
        db.close()
        scope.cancel()
        runCatching { server.shutdown() }
    }

    private fun test(block: suspend () -> Unit) = runBlocking { withTimeout(20_000) { block() } }

    @Test
    fun `refresh stores the day and the ui reads it from room`() = test {
        server.enqueue(jsonResponse(200, TripFixtures.VIAJES_OK))

        val result = repository.refreshDay(today)

        assertEquals("/app/viajes?fecha=2026-11-04", server.takeRequest().path)
        assertTrue(result is AppResult.Success)
        val day = repository.observeDay(today).first()
        assertEquals(listOf(252L), day.trips.map { it.id })
        assertEquals(clock.instant, day.fetchedAt)
        assertEquals(1, repository.observeTrip(252).first()!!.stops.size)
    }

    @Test
    fun `an empty day still records when it was downloaded`() = test {
        server.enqueue(jsonResponse(200, "[]"))

        repository.refreshDay(today)

        val day = repository.observeDay(today).first()
        assertTrue(day.trips.isEmpty())
        assertEquals(clock.instant, day.fetchedAt)
    }

    @Test
    fun `a never downloaded day has no fetch time`() = test {
        assertNull(repository.observeDay(today).first().fetchedAt)
    }

    @Test
    fun `an active trip from yesterday lives in both days until neither returns it`() = test {
        val carriedOver = TripFixtures.trip(id = 7, date = yesterday.toString())
        val todays = TripFixtures.VIAJES_OK.trim().removePrefix("[").removeSuffix("]")

        server.enqueue(jsonResponse(200, TripFixtures.list(carriedOver, todays)))
        repository.refreshDay(today)
        server.enqueue(jsonResponse(200, TripFixtures.list(carriedOver)))
        repository.refreshDay(yesterday)

        assertEquals(listOf(7L, 252L), repository.observeDay(today).first().trips.map { it.id })
        assertEquals(listOf(7L), repository.observeDay(yesterday).first().trips.map { it.id })

        // Hoy ya no lo trae (terminó), pero la consulta de ayer todavía lo tiene.
        server.enqueue(jsonResponse(200, TripFixtures.list(todays)))
        repository.refreshDay(today)
        assertEquals(listOf(252L), repository.observeDay(today).first().trips.map { it.id })
        assertNotNull(repository.observeTrip(7).first())

        server.enqueue(jsonResponse(200, "[]"))
        repository.refreshDay(yesterday)
        assertNull(repository.observeTrip(7).first())
    }

    @Test
    fun `no network keeps the cached day and its fetch time`() = test {
        server.enqueue(jsonResponse(200, TripFixtures.VIAJES_OK))
        repository.refreshDay(today)
        val cachedAt = clock.instant
        clock.instant = clock.instant.plusSeconds(600)
        server.shutdown()

        val result = repository.refreshDay(today) as AppResult.Failure

        assertEquals(DataError.NoConnection, result.error)
        val day = repository.observeDay(today).first()
        assertEquals(listOf(252L), day.trips.map { it.id })
        assertEquals(cachedAt, day.fetchedAt)
    }

    @Test
    fun `a new arrival time replaces the cached stop`() = test {
        server.enqueue(jsonResponse(200, TripFixtures.list(TripFixtures.trip(id = 7, date = today.toString(), arrivedAt = null))))
        repository.refreshDay(today)
        assertEquals(0, repository.observeTrip(7).first()!!.registeredStops)

        server.enqueue(jsonResponse(200, TripFixtures.list(TripFixtures.trip(id = 7, date = today.toString(), arrivedAt = "2026-11-04T07:12:00"))))
        repository.refreshDay(today)

        val trip = repository.observeTrip(7).first()!!
        assertEquals(1, trip.registeredStops)
        assertEquals(2, trip.stops.size)
    }

    @Test
    fun `refreshing a trip asks for the trip's own date`() = test {
        server.enqueue(jsonResponse(200, TripFixtures.list(TripFixtures.trip(id = 7, date = yesterday.toString()))))
        repository.refreshDay(today)
        server.takeRequest()
        server.enqueue(jsonResponse(200, TripFixtures.list(TripFixtures.trip(id = 7, date = yesterday.toString()))))

        repository.refreshTrip(7)

        assertEquals("/app/viajes?fecha=2026-11-03", server.takeRequest().path)
    }

    @Test
    fun `server validation error comes back typed with its message`() = test {
        server.enqueue(jsonResponse(400, TripFixtures.VIAJES_ERROR_FECHA))

        val error = (repository.refreshDay(today) as AppResult.Failure).error as DataError.Server

        assertEquals(ApiErrorCode.INVALID_DATA, error.code)
        assertEquals("fecha: formato YYYY-MM-DD", error.message)
    }

    @Test
    fun `days that fall outside the selectable range are pruned`() = test {
        val oldDay = LocalDate.of(2026, 10, 28)
        server.enqueue(jsonResponse(200, TripFixtures.list(TripFixtures.trip(id = 5, date = oldDay.toString()))))
        repository.refreshDay(oldDay)
        assertNotNull(repository.observeDay(oldDay).first().fetchedAt)

        clock.instant = Instant.parse("2026-11-20T16:00:00Z")
        server.enqueue(jsonResponse(200, "[]"))
        repository.refreshDay(LocalDate.of(2026, 11, 20))

        assertNull(repository.observeDay(oldDay).first().fetchedAt)
        assertNull(repository.observeTrip(5).first())
    }

    @Test
    fun `closing the session clears the trip cache`() = test {
        server.enqueue(jsonResponse(200, TripFixtures.VIAJES_OK))
        repository.refreshDay(today)

        TripCacheCleaner(db.tripDao()).onSessionEnded(SessionEndReason.LoggedOut)

        val day = repository.observeDay(today).first()
        assertTrue(day.trips.isEmpty())
        assertNull(day.fetchedAt)
    }

    @Test
    fun `a queued action is applied right away and counted as pending`() = test {
        server.enqueue(jsonResponse(200, TripFixtures.VIAJES_OK))
        repository.refreshDay(today)
        val tapped = Instant.parse("2026-11-04T16:05:00Z")

        repository.submit(252, TripCommand.Confirm, tapped)

        val trip = repository.observeTrip(252).first()!!
        assertEquals(TripStatus.CONFIRMED, trip.status)
        assertNull("el nombre del servidor ya no corresponde", trip.statusName)
        assertEquals(tapped, trip.confirmedAt!!.toInstant())
        assertEquals(1, trip.pendingActions)
        assertEquals(TripStatus.CONFIRMED, repository.observeDay(today).first().trips.single().status)
        assertEquals(1, repository.observePendingActionCount().first())
    }

    @Test
    fun `the queued body carries the tap time with offset and omits missing coordinates`() = test {
        repository.submit(252, TripCommand.StartRoute(location = null), Instant.parse("2026-11-04T15:45:00Z"))

        val row = db.pendingActionDao().nextPending(1, emptyList())!!
        assertEquals("inicio_recorrido", row.type)
        assertEquals("""{"fecha":"2026-11-04T09:45:00-06:00"}""", row.bodyJson)
    }

    @Test
    fun `another operator's queue does not touch this operator's trips`() = test {
        server.enqueue(jsonResponse(200, TripFixtures.VIAJES_OK))
        repository.refreshDay(today)
        db.pendingActionDao().insert(
            TripCommand.Confirm.toEntity(operatorId = 99, tripId = 252, eventAt = clock.instant, createdAt = 0, json = NetworkJson)
        )

        assertEquals(TripStatus.SCHEDULED, repository.observeTrip(252).first()!!.status)
        assertEquals(0, repository.observePendingActionCount().first())
    }

    @Test
    fun `rejected actions are listed for the trip until dismissed`() = test {
        repository.submit(252, TripCommand.Confirm, clock.instant)
        val row = db.pendingActionDao().nextPending(1, emptyList())!!
        db.pendingActionDao().markRejected(row.id, "VIAJE_DESCONFIRMADO", "Monitoreo desconfirmó este viaje")

        val rejected = repository.observeRejectedActions(252).first().single()
        assertEquals(PendingTripAction.Kind.CONFIRM, rejected.kind)
        assertEquals("Monitoreo desconfirmó este viaje", rejected.errorMessage)
        assertEquals(0, repository.observePendingActionCount().first())

        repository.dismissRejectedAction(rejected.id)

        assertTrue(repository.observeRejectedActions(252).first().isEmpty())
    }
}
