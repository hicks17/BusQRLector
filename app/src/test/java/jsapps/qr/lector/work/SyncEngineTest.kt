package jsapps.qr.lector.work

import android.app.Application
import jsapps.qr.lector.core.commands.RemoteCommandSink
import jsapps.qr.lector.core.database.entity.LocationPointEntity
import jsapps.qr.lector.core.network.NetworkJson
import jsapps.qr.lector.core.sync.SyncOutcome
import jsapps.qr.lector.feature.location.data.PointUploader
import jsapps.qr.lector.feature.location.data.TrackingStatusStore
import jsapps.qr.lector.feature.location.data.remote.PositionsApi
import jsapps.qr.lector.feature.trips.data.PendingActionSender
import jsapps.qr.lector.feature.trips.data.TripRepositoryImpl
import jsapps.qr.lector.feature.trips.data.remote.TripActionsApi
import jsapps.qr.lector.feature.trips.data.remote.TripsApi
import jsapps.qr.lector.feature.trips.domain.TripCommand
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
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SyncEngineTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dispatcher = RoutingDispatcher()
    private val server = MockWebServer().apply { dispatcher = this@SyncEngineTest.dispatcher }
    private val db = inMemoryDatabase()
    private val clock = MutableClock(Instant.parse("2026-11-04T16:20:00Z"))

    @After
    fun tearDown() {
        db.close()
        scope.cancel()
        runCatching { server.shutdown() }
    }

    private fun engine(): Pair<SyncEngine, TripRepositoryImpl> = runBlocking {
        server.start()
        val env = TestEnvironment(scope, tmp.root).apply { login() }
        val retrofit = server.retrofit { runBlocking { env.secureStore.currentSession()?.token } }
        val trips = TripRepositoryImpl(
            retrofit.create(TripsApi::class.java), env.apiCaller, db.tripDao(), db.pendingActionDao(), env.sessionManager, NetworkJson, clock,
        )
        val sender = PendingActionSender(
            db, db.pendingActionDao(), db.tripDao(), retrofit.create(TripActionsApi::class.java), env.apiCaller,
            env.sessionManager, trips, NetworkJson, clock,
        )
        val uploader = PointUploader(
            db.locationPointDao(), retrofit.create(PositionsApi::class.java), env.apiCaller, env.sessionManager, TrackingStatusStore(), clock,
            RemoteCommandSink {}, NetworkJson,
        )
        db.locationPointDao().insert(
            LocationPointEntity(operatorId = 1, lat = 25.7466, lng = -100.3611, speedKmh = null, bearing = null,
                accuracyMeters = 5.0, battery = 80, recordedAt = clock.millis(), createdAt = clock.millis())
        )
        SyncEngine(sender, uploader) to trips
    }

    @Test
    fun `actions go before points`() = runBlocking {
        val (engine, trips) = engine()
        trips.submit(252, TripCommand.Confirm, clock.instant)
        dispatcher.on("POST", "/app/viajes/252/confirmar", jsonResponse(200, """{"id":252,"estatus":"confirmado","ya_registrado":false}"""))
        dispatcher.on("POST", "/app/posiciones", jsonResponse(200, """{"recibidos":1,"guardados":1}"""))

        assertEquals(SyncOutcome.Done, engine.drainAll())

        val posts = dispatcher.calls.filter { it.method == "POST" }.map { it.path }
        assertEquals(listOf("/app/viajes/252/confirmar", "/app/posiciones"), posts)
    }

    @Test
    fun `a 401 on actions pauses everything without sending points`() = runBlocking {
        val (engine, trips) = engine()
        trips.submit(252, TripCommand.Confirm, clock.instant)
        dispatcher.on("POST", "/app/viajes/252/confirmar", jsonResponse(401, ApiFixtures.SESION_CERRADA))

        assertEquals(SyncOutcome.Paused, engine.drainAll())

        assertTrue(dispatcher.callsTo("POST", "/app/posiciones").isEmpty())
    }
}
