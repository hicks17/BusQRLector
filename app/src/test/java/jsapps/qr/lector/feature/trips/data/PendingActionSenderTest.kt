package jsapps.qr.lector.feature.trips.data

import android.app.Application
import jsapps.qr.lector.core.common.GeoPoint
import jsapps.qr.lector.core.database.AppDatabase
import jsapps.qr.lector.core.network.NetworkJson
import jsapps.qr.lector.core.sync.SyncOutcome
import jsapps.qr.lector.feature.trips.data.mapper.toEntity
import jsapps.qr.lector.feature.trips.data.remote.TripActionsApi
import jsapps.qr.lector.feature.trips.data.remote.TripsApi
import jsapps.qr.lector.feature.trips.domain.PendingTripAction
import jsapps.qr.lector.feature.trips.domain.TripCommand
import jsapps.qr.lector.feature.trips.domain.TripStatus
import jsapps.qr.lector.testing.ApiFixtures
import jsapps.qr.lector.testing.MutableClock
import jsapps.qr.lector.testing.RoutingDispatcher
import jsapps.qr.lector.testing.TestEnvironment
import jsapps.qr.lector.testing.TripFixtures
import jsapps.qr.lector.testing.inMemoryDatabase
import jsapps.qr.lector.testing.jsonResponse
import jsapps.qr.lector.testing.retrofit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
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
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class PendingActionSenderTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dispatcher = RoutingDispatcher()
    private lateinit var server: MockWebServer
    private lateinit var db: AppDatabase
    private lateinit var env: TestEnvironment
    private lateinit var repository: TripRepositoryImpl
    private lateinit var sender: PendingActionSender

    private val clock = MutableClock(Instant.parse("2026-11-04T16:00:00Z"))
    private val today = LocalDate.of(2026, 11, 4)
    private val tapped = Instant.parse("2026-11-04T16:05:00Z")

    @Before
    fun setUp() = runBlocking {
        server = MockWebServer().apply {
            dispatcher = this@PendingActionSenderTest.dispatcher
            start()
        }
        db = inMemoryDatabase()
        env = TestEnvironment(scope, tmp.root)
        env.login(token = "token-a")
        val retrofit = server.retrofit { runBlocking { env.secureStore.currentSession()?.token } }
        repository = TripRepositoryImpl(
            api = retrofit.create(TripsApi::class.java),
            apiCaller = env.apiCaller,
            tripDao = db.tripDao(),
            pendingActionDao = db.pendingActionDao(),
            sessionManager = env.sessionManager,
            json = NetworkJson,
            clock = clock,
        )
        sender = PendingActionSender(
            db = db,
            pendingActionDao = db.pendingActionDao(),
            tripDao = db.tripDao(),
            api = retrofit.create(TripActionsApi::class.java),
            apiCaller = env.apiCaller,
            sessionManager = env.sessionManager,
            tripRepository = repository,
            json = NetworkJson,
            clock = clock,
        )
        // Caché inicial: 252 programado y 7 en traslado con paradas 11 y 12.
        dispatcher.on(
            "GET", "/app/viajes",
            jsonResponse(
                200,
                TripFixtures.list(
                    TripFixtures.VIAJES_OK.trim().removePrefix("[").removeSuffix("]"),
                    TripFixtures.trip(id = 7, date = today.toString(), status = "en_traslado", arrivedAt = null),
                ),
            ),
        )
        repository.refreshDay(today)
        dispatcher.calls.clear()
    }

    @After
    fun tearDown() {
        db.close()
        scope.cancel()
        runCatching { server.shutdown() }
    }

    private fun test(block: suspend () -> Unit) = runBlocking { withTimeout(20_000) { block() } }

    private suspend fun pendingRows() = db.pendingActionDao().observeForOperator(1).first()

    private val ok = """{ "id": 252, "estatus": "confirmado", "ya_registrado": false }"""

    @Test
    fun `a confirmed action is sent with its stored body, removed from the queue and kept applied`() = test {
        repository.submit(252, TripCommand.Confirm, tapped)
        dispatcher.on("POST", "/app/viajes/252/confirmar", jsonResponse(200, ok))

        assertEquals(SyncOutcome.Done, sender.drain())

        val call = dispatcher.callsTo("POST", "/app/viajes/252/confirmar").single()
        assertEquals("""{"fecha":"2026-11-04T10:05:00-06:00"}""", call.body)
        assertEquals("Bearer token-a", call.authorization)
        assertTrue(pendingRows().isEmpty())
        val trip = repository.observeTrip(252).first()!!
        assertEquals("sin flashazo al estatus anterior", TripStatus.CONFIRMED, trip.status)
        assertEquals(0, trip.pendingActions)
        assertEquals(tapped, trip.confirmedAt!!.toInstant())
        assertEquals("fecha=2026-11-04", dispatcher.callsTo("GET", "/app/viajes").single().query)
    }

    @Test
    fun `ya_registrado true is a success too`() = test {
        repository.submit(252, TripCommand.Confirm, tapped)
        dispatcher.on("POST", "/app/viajes/252/confirmar", jsonResponse(200, """{ "id": 252, "estatus": "confirmado", "ya_registrado": true }"""))

        assertEquals(SyncOutcome.Done, sender.drain())

        assertTrue(pendingRows().isEmpty())
    }

    @Test
    fun `a 409 is rejected with the server message and never sent again`() = test {
        repository.submit(252, TripCommand.Confirm, tapped)
        val message = "Monitoreo desconfirmó este viaje; no se puede volver a confirmar desde la app. Comunícate con monitoreo."
        dispatcher.on("POST", "/app/viajes/252/confirmar", jsonResponse(409, """{ "message": "$message", "codigo": "VIAJE_DESCONFIRMADO" }"""))

        assertEquals(SyncOutcome.Done, sender.drain())
        sender.drain()

        assertEquals(1, dispatcher.callsTo("POST", "/app/viajes/252/confirmar").size)
        val row = pendingRows().single()
        assertEquals("rejected", row.state)
        assertEquals("VIAJE_DESCONFIRMADO", row.lastErrorCode)
        assertEquals(message, row.lastError)
        assertEquals("se recarga el viaje: el servidor manda", 1, dispatcher.callsTo("GET", "/app/viajes").size)
        assertEquals(TripStatus.SCHEDULED, repository.observeTrip(252).first()!!.status)
    }

    @Test
    fun `a 5xx blocks the rest of that trip but lets other trips go`() = test {
        repository.submit(7, TripCommand.ArriveAtStop(stopId = 11, location = null), tapped)
        repository.submit(7, TripCommand.Finish(passengers = 10, km = null), tapped.plusSeconds(60))
        repository.submit(252, TripCommand.Confirm, tapped.plusSeconds(120))
        dispatcher.on("POST", "/app/viajes/7/paradas/11", jsonResponse(500, """{ "message": "x", "codigo": "ERROR_INTERNO" }"""))
        dispatcher.on("POST", "/app/viajes/252/confirmar", jsonResponse(200, ok))

        val outcome = sender.drain()

        assertEquals(SyncOutcome.RetryLater(attempts = 1), outcome)
        assertTrue("FIFO: no se finaliza antes que la parada", dispatcher.callsTo("POST", "/app/viajes/7/finalizar").isEmpty())
        assertEquals(1, dispatcher.callsTo("POST", "/app/viajes/252/confirmar").size)
        val rows = pendingRows()
        assertEquals(listOf("parada", "finalizar"), rows.map { it.type })
        assertEquals(1, rows.first().attempts)
        assertEquals("ERROR_INTERNO", rows.first().lastErrorCode)
    }

    @Test
    fun `without network the pass stops and nothing is lost`() = test {
        repository.submit(252, TripCommand.Confirm, tapped)
        repository.submit(7, TripCommand.ArriveAtStop(stopId = 11, location = null), tapped)
        server.shutdown()

        assertEquals(SyncOutcome.RetryLater(attempts = 1), sender.drain())

        val rows = pendingRows()
        assertEquals(2, rows.size)
        assertTrue(rows.all { it.state == "pending" })
        assertEquals("solo se intentó la primera", listOf(1, 0), rows.map { it.attempts })
    }

    @Test
    fun `a 401 pauses the queue and closes the session without losing the action`() = test {
        repository.submit(252, TripCommand.Confirm, tapped)
        dispatcher.on("POST", "/app/viajes/252/confirmar", jsonResponse(401, ApiFixtures.SESION_CERRADA))

        assertEquals(SyncOutcome.Paused, sender.drain())

        assertNull(env.secureStore.currentSession())
        assertEquals("pending", pendingRows().single().state)
    }

    @Test
    fun `actions older than 7 days are expired instead of sent`() = test {
        val old = clock.instant.minusMillis(TimeUnit.DAYS.toMillis(8))
        db.pendingActionDao().insert(
            TripCommand.Confirm.toEntity(operatorId = 1, tripId = 252, eventAt = old, createdAt = old.toEpochMilli(), json = NetworkJson)
        )

        assertEquals(SyncOutcome.Done, sender.drain())

        assertTrue(dispatcher.callsTo("POST", "/app/viajes/252/confirmar").isEmpty())
        assertEquals(PendingTripAction.EXPIRED_CODE, pendingRows().single().lastErrorCode)
    }

    @Test
    fun `a finish being synced never makes the trip look active again`() = test {
        // Invariante del servicio de ubicación. En el teléfono, con viaje y cola en Flows distintos, por unos ms se veía la
        // cola vacía con el viaje aún en traslado y la app se cerraba (ForegroundServiceDidNotStartInTimeException). Esa
        // carrera depende del orden de las consultas de Room y aquí no se reproduce siempre: la prueba fija el invariante.
        repository.submit(7, TripCommand.Finish(passengers = 5, km = null), tapped)
        dispatcher.on("POST", "/app/viajes/7/finalizar", jsonResponse(200, """{ "id": 7, "estatus": "terminado", "ya_registrado": false }"""))
        dispatcher.on(
            "GET", "/app/viajes",
            jsonResponse(200, TripFixtures.list(TripFixtures.trip(id = 7, date = today.toString(), status = "terminado"))),
        )
        val emissions = CopyOnWriteArrayList<Set<Long>>()
        val collector = scope.launch { repository.observeActiveTrips().collect { trips -> emissions += trips.map { it.id }.toSet() } }
        while (emissions.isEmpty()) delay(10)

        assertEquals(SyncOutcome.Done, sender.drain())
        delay(300)
        collector.cancel()

        assertTrue("emisiones: $emissions", emissions.none { 7L in it })
    }

    @Test
    fun `stop arrival and finish hit their routes and update the cache`() = test {
        repository.submit(7, TripCommand.ArriveAtStop(stopId = 12, location = GeoPoint(25.70, -100.30)), tapped)
        repository.submit(7, TripCommand.Finish(passengers = 23, km = 18.7), tapped.plusSeconds(600))
        dispatcher.on("POST", "/app/viajes/7/paradas/12", jsonResponse(200, """{ "id": 120, "hora_registro": "2026-11-04T10:05:00", "estatus": "en_curso", "ya_registrado": false }"""))
        dispatcher.on("POST", "/app/viajes/7/finalizar", jsonResponse(200, """{ "id": 7, "estatus": "terminado", "ya_registrado": false }"""))

        assertEquals(SyncOutcome.Done, sender.drain())

        assertEquals(
            """{"fecha":"2026-11-04T10:05:00-06:00","lat":25.7,"lng":-100.3}""",
            dispatcher.callsTo("POST", "/app/viajes/7/paradas/12").single().body,
        )
        assertEquals(
            """{"fecha":"2026-11-04T10:15:00-06:00","pasajeros":23,"km":18.7}""",
            dispatcher.callsTo("POST", "/app/viajes/7/finalizar").single().body,
        )
        val trip = repository.observeTrip(7).first()!!
        assertEquals(TripStatus.FINISHED, trip.status)
        assertEquals(23, trip.reportedPassengers)
        assertEquals(18.7, trip.traveledKm!!, 0.0)
        assertEquals(tapped, trip.stops.single { it.id == 12L }.arrivedAt!!.toInstant())
        assertEquals("la primera llegada inició el viaje", tapped, trip.startedAt!!.toInstant())
    }

    @Test
    fun `only the logged in operator's actions are sent`() = test {
        db.pendingActionDao().insert(
            TripCommand.Confirm.toEntity(operatorId = 99, tripId = 252, eventAt = tapped, createdAt = clock.millis(), json = NetworkJson)
        )

        assertEquals(SyncOutcome.Done, sender.drain())

        assertTrue(dispatcher.calls.isEmpty())
        assertEquals(1, db.pendingActionDao().observeForOperator(99).first().size)
    }

    @Test
    fun `a note goes to notas once and a 201 removes it without reloading the trip`() = test {
        repository.submit(252, TripCommand.AddNote("El pasajero de la parada 3 avisó que no viaja"), tapped)
        dispatcher.on("POST", "/app/viajes/252/notas", jsonResponse(201, """{ "id": 6 }"""))

        assertEquals(SyncOutcome.Done, sender.drain())
        sender.drain()

        val call = dispatcher.callsTo("POST", "/app/viajes/252/notas").single()
        assertEquals("""{"nota":"El pasajero de la parada 3 avisó que no viaja"}""", call.body)
        assertTrue(pendingRows().isEmpty())
        assertTrue("una nota no cambia el viaje", dispatcher.callsTo("GET", "/app/viajes").isEmpty())
        assertEquals(TripStatus.SCHEDULED, repository.observeTrip(252).first()!!.status)
    }

    @Test
    fun `an incident goes to incidencias and is accepted on a finished trip`() = test {
        repository.submit(252, TripCommand.ReportIncident(typeId = 1, formal = TripCommand.FormalIncident(4, 2), comment = "Ponchadura", location = null), tapped)
        dispatcher.on("POST", "/app/viajes/252/incidencias", jsonResponse(201, """{ "viaje_incidencia_id": 1, "incidente_id": 15 }"""))

        assertEquals(SyncOutcome.Done, sender.drain())

        assertEquals(
            """{"viaje_incidencia_tipo_id":1,"incidente_causa_id":4,"incidente_efecto_id":2,"comentario":"Ponchadura","fecha":"2026-11-04T10:05:00-06:00"}""",
            dispatcher.callsTo("POST", "/app/viajes/252/incidencias").single().body,
        )
        assertTrue(pendingRows().isEmpty())
    }

    @Test
    fun `CATALOGO_INVALIDO rejects the incident with the server message`() = test {
        repository.submit(252, TripCommand.ReportIncident(typeId = 99, formal = null, comment = null, location = null), tapped)
        dispatcher.on(
            "POST", "/app/viajes/252/incidencias",
            jsonResponse(400, """{ "message": "El tipo de incidencia no existe", "codigo": "CATALOGO_INVALIDO" }"""),
        )

        sender.drain()

        val row = pendingRows().single()
        assertEquals("rejected", row.state)
        assertEquals("CATALOGO_INVALIDO", row.lastErrorCode)
        assertEquals("El tipo de incidencia no existe", row.lastError)
        assertEquals(PendingTripAction.Kind.INCIDENT, repository.observeRejectedActions(252).first().single().kind)
    }

    @Test
    fun `a note waits behind an earlier action of the same trip that could not be sent`() = test {
        repository.submit(252, TripCommand.Confirm, tapped)
        repository.submit(252, TripCommand.AddNote("Voy en camino"), tapped.plusSeconds(60))
        dispatcher.on("POST", "/app/viajes/252/confirmar", jsonResponse(503, """{ "message": "Ocurrió un error", "codigo": "ERROR_INTERNO" }"""))

        assertTrue(sender.drain() is SyncOutcome.RetryLater)

        assertTrue(dispatcher.callsTo("POST", "/app/viajes/252/notas").isEmpty())
        assertEquals(2, pendingRows().size)
    }
}
