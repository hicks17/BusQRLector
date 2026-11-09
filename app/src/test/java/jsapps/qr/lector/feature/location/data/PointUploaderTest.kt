package jsapps.qr.lector.feature.location.data

import android.app.Application
import jsapps.qr.lector.core.commands.RemoteCommand
import jsapps.qr.lector.core.database.AppDatabase
import jsapps.qr.lector.core.database.entity.LocationPointEntity
import jsapps.qr.lector.core.network.NetworkJson
import jsapps.qr.lector.core.sync.SyncOutcome
import jsapps.qr.lector.feature.location.data.remote.PositionsApi
import jsapps.qr.lector.testing.ApiFixtures
import jsapps.qr.lector.testing.MutableClock
import jsapps.qr.lector.testing.RoutingDispatcher
import jsapps.qr.lector.testing.TestEnvironment
import jsapps.qr.lector.testing.inMemoryDatabase
import jsapps.qr.lector.testing.jsonResponse
import jsapps.qr.lector.testing.retrofit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class PointUploaderTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dispatcher = RoutingDispatcher()
    private val server = MockWebServer().apply { dispatcher = this@PointUploaderTest.dispatcher }
    private val db: AppDatabase = inMemoryDatabase()
    private val status = TrackingStatusStore()
    private val clock = MutableClock(Instant.parse("2026-11-04T16:20:00Z"))
    private val t0 = Instant.parse("2026-11-04T16:15:00Z").toEpochMilli()
    private lateinit var env: TestEnvironment
    private lateinit var uploader: PointUploader
    private val received = CopyOnWriteArrayList<RemoteCommand>()

    private val ok = """
{
  "recibidos": 2,
  "guardados": 2,
  "descartados": { "precision": 0, "fecha": 0, "salto": 0, "duplicado": 0 },
  "viaje_id": 252,
  "ultima_fecha": "2026-11-04T16:15:10.000Z",
  "comandos": []
}
"""
    private val tooLarge = """{ "message": "Máximo 500 puntos por lote; divide el envío", "codigo": "LOTE_DEMASIADO_GRANDE" }"""
    private val invalid =
        """{ "message": "puntos.0.fecha: debe ser fecha ISO 8601 con zona, p. ej. 2026-11-04T07:15:00-06:00", "codigo": "DATOS_INVALIDOS", "errores": [ { "...": "..." } ] }"""

    private fun setUp(maxBatchSize: Int = 500) = runBlocking {
        server.start()
        env = TestEnvironment(scope, tmp.root)
        env.login(token = "token-a", maxBatchSize = maxBatchSize)
        val retrofit = server.retrofit { runBlocking { env.secureStore.currentSession()?.token } }
        uploader = PointUploader(
            db.locationPointDao(), retrofit.create(PositionsApi::class.java), env.apiCaller, env.sessionManager, status, clock,
            { received += it }, NetworkJson,
        )
    }

    @After
    fun tearDown() {
        db.close()
        scope.cancel()
        runCatching { server.shutdown() }
    }

    private fun test(maxBatchSize: Int = 500, block: suspend () -> Unit) {
        setUp(maxBatchSize)
        runBlocking { withTimeout(20_000) { block() } }
    }

    private suspend fun insert(count: Int, operatorId: Long = 1) = repeat(count) { i ->
        db.locationPointDao().insert(
            LocationPointEntity(
                operatorId = operatorId, lat = 25.746612, lng = -100.361105,
                speedKmh = if (i == 0) 42.5 else null, bearing = if (i == 0) 135.0 else null,
                accuracyMeters = if (i == 0) 8.0 else null, battery = if (i == 0) 81 else null,
                recordedAt = t0 + i * 10_000L, createdAt = t0,
            )
        )
    }

    private suspend fun queued(operatorId: Long = 1) = db.locationPointDao().observeCount(operatorId).first()

    private fun pointsIn(call: RoutingDispatcher.Call) =
        NetworkJson.parseToJsonElement(call.body).jsonObject["puntos"]!!.jsonArray

    @Test
    fun `a 200 removes every point sent, oldest first, with the documented body`() = test {
        insert(2)
        dispatcher.on("POST", "/app/posiciones", jsonResponse(200, ok))

        assertEquals(SyncOutcome.Done, uploader.drain())

        val call = dispatcher.callsTo("POST", "/app/posiciones").single()
        assertEquals("Bearer token-a", call.authorization)
        assertEquals(
            """{"puntos":[""" +
                """{"lat":25.746612,"lng":-100.361105,"velocidad":42.5,"rumbo":135.0,"precision":8.0,"bateria":81,"fecha":"2026-11-04T10:15:00-06:00"},""" +
                """{"lat":25.746612,"lng":-100.361105,"fecha":"2026-11-04T10:15:10-06:00"}]}""",
            call.body,
        )
        assertEquals(0, queued())
        assertEquals(clock.instant, status.status.value.lastUploadAt)
        assertFalse(status.status.value.lastUploadFailed)
    }

    @Test
    fun `commands in the response go to the command sink and malformed ones are skipped`() = test {
        insert(1)
        val withCommands = ok.replace(
            "\"comandos\": []",
            """"comandos": [ { "id": 42, "tipo": "ping", "creado": "2026-11-04T10:18:44" }, { "tipo": "ping" }, "x" ]""",
        )
        dispatcher.on("POST", "/app/posiciones", jsonResponse(200, withCommands))

        assertEquals(SyncOutcome.Done, uploader.drain())

        assertEquals(listOf(RemoteCommand(id = 42, type = "ping")), received)
        assertEquals(0, queued())
    }

    @Test
    fun `batches follow lote_maximo from the login config`() = test(maxBatchSize = 2) {
        insert(5)
        dispatcher.responder = { jsonResponse(200, ok) }

        assertEquals(SyncOutcome.Done, uploader.drain())

        assertEquals(listOf(2, 2, 1), dispatcher.calls.map { pointsIn(it).size })
        assertEquals(0, queued())
    }

    @Test
    fun `a 413 splits the batch until the server takes it`() = test {
        insert(5)
        dispatcher.responder = { call -> if (pointsIn(call).size > 2) jsonResponse(413, tooLarge) else jsonResponse(200, ok) }

        assertEquals(SyncOutcome.Done, uploader.drain())

        assertEquals(listOf(5, 2, 3, 1, 2), dispatcher.calls.map { pointsIn(it).size })
        assertEquals(0, queued())
    }

    @Test
    fun `a 400 drops that batch and keeps going`() = test(maxBatchSize = 2) {
        insert(3)
        dispatcher.on("POST", "/app/posiciones", jsonResponse(400, invalid), jsonResponse(200, ok))

        assertEquals(SyncOutcome.Done, uploader.drain())

        assertEquals(2, dispatcher.calls.size)
        assertEquals(0, queued())
    }

    @Test
    fun `server errors keep the points and count consecutive failures for the backoff`() = test {
        insert(3)
        dispatcher.fallback = jsonResponse(500, """{ "message": "x", "codigo": "ERROR_INTERNO" }""")

        assertEquals(SyncOutcome.RetryLater(1), uploader.drain())
        assertEquals(SyncOutcome.RetryLater(2), uploader.drain())

        assertEquals(3, queued())
        assertTrue(status.status.value.lastUploadFailed)

        dispatcher.fallback = jsonResponse(200, ok)
        assertEquals(SyncOutcome.Done, uploader.drain())
        assertEquals(0, queued())
        assertFalse(status.status.value.lastUploadFailed)
    }

    @Test
    fun `without network the points stay queued`() = test {
        insert(2)
        server.shutdown()

        assertEquals(SyncOutcome.RetryLater(1), uploader.drain())

        assertEquals(2, queued())
    }

    @Test
    fun `a 401 pauses the queue and keeps the points`() = test {
        insert(2)
        dispatcher.on("POST", "/app/posiciones", jsonResponse(401, ApiFixtures.SESION_CERRADA))

        assertEquals(SyncOutcome.Paused, uploader.drain())

        assertEquals(2, queued())
        assertNull(env.secureStore.currentSession())
    }

    @Test
    fun `only the logged in operator's points are sent`() = test {
        insert(2, operatorId = 99)

        assertEquals(SyncOutcome.Done, uploader.drain())

        assertTrue(dispatcher.calls.isEmpty())
        assertEquals(2, queued(operatorId = 99))
    }
}
