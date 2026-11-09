package jsapps.qr.lector.work

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import jsapps.qr.lector.core.commands.RemoteCommandSink
import jsapps.qr.lector.core.database.entity.LocationPointEntity
import jsapps.qr.lector.core.database.entity.TripOdometerEntity
import jsapps.qr.lector.core.network.NetworkJson
import jsapps.qr.lector.feature.location.data.PointUploader
import jsapps.qr.lector.feature.location.data.TrackingStatusStore
import jsapps.qr.lector.feature.location.data.remote.PositionsApi
import jsapps.qr.lector.core.session.SessionEndReason
import jsapps.qr.lector.feature.trips.data.PendingActionSender
import jsapps.qr.lector.feature.trips.data.TripRepositoryImpl
import jsapps.qr.lector.feature.trips.data.mapper.toEntity
import jsapps.qr.lector.feature.trips.data.remote.TripActionsApi
import jsapps.qr.lector.feature.trips.data.remote.TripsApi
import jsapps.qr.lector.feature.trips.domain.TripCommand
import jsapps.qr.lector.testing.MutableClock
import jsapps.qr.lector.testing.TestEnvironment
import jsapps.qr.lector.testing.inMemoryDatabase
import jsapps.qr.lector.testing.retrofit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SyncSchedulingTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val server = MockWebServer()
    private val db = inMemoryDatabase()
    private lateinit var scheduler: SyncScheduler

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        server.start()
        val env = TestEnvironment(scope, tmp.root)
        val retrofit = server.retrofit()
        val clock = MutableClock(Instant.parse("2026-11-04T16:00:00Z"))
        val repository = TripRepositoryImpl(
            retrofit.create(TripsApi::class.java), env.apiCaller, db.tripDao(), db.pendingActionDao(), env.sessionManager, NetworkJson, clock,
        )
        val sender = PendingActionSender(
            db, db.pendingActionDao(), db.tripDao(), retrofit.create(TripActionsApi::class.java), env.apiCaller,
            env.sessionManager, repository, NetworkJson, clock,
        )
        val uploader = PointUploader(
            db.locationPointDao(), retrofit.create(PositionsApi::class.java), env.apiCaller, env.sessionManager,
            TrackingStatusStore(), clock, RemoteCommandSink {}, NetworkJson,
        )
        scheduler = SyncScheduler(context, scope, SyncEngine(sender, uploader))
    }

    @After
    fun tearDown() {
        db.close()
        scope.cancel()
        runCatching { server.shutdown() }
    }

    private fun work(): List<WorkInfo> =
        WorkManager.getInstance(context).getWorkInfosForUniqueWork(SyncScheduler.WORK_NAME).get()

    @Test
    fun `a retry is a unique job that waits for network and the backoff delay`() = runBlocking {
        scheduler.scheduleRetry(failedAttempts = 3)

        val info = work().single()
        assertEquals(WorkInfo.State.ENQUEUED, info.state)
        assertEquals(NetworkType.CONNECTED, info.constraints.requiredNetworkType)
        assertEquals(TimeUnit.MINUTES.toMillis(2), info.initialDelayMillis)
    }

    @Test
    fun `a new retry replaces the pending one instead of piling up`() = runBlocking {
        scheduler.scheduleRetry(failedAttempts = 5)
        scheduler.scheduleRetry(failedAttempts = 1)

        val infos = work().filter { it.state == WorkInfo.State.ENQUEUED }
        assertEquals(1, infos.size)
        assertEquals(TimeUnit.SECONDS.toMillis(30), infos.single().initialDelayMillis)
    }

    @Test
    fun `logout clears the queue and cancels the job, a 401 keeps both`() = runBlocking {
        val dao = db.pendingActionDao()
        dao.insert(TripCommand.Confirm.toEntity(1, 252, Instant.EPOCH, 0, NetworkJson))
        scheduler.scheduleRetry(1)
        val points = db.locationPointDao()
        points.insert(LocationPointEntity(operatorId = 1, lat = 25.7, lng = -100.3, speedKmh = null, bearing = null, accuracyMeters = 5.0, battery = 80, recordedAt = 1, createdAt = 1))
        points.upsertOdometer(TripOdometerEntity(tripId = 252, km = 3.2, lastLat = null, lastLng = null, lastRecordedAt = null))
        val cleaner = PendingActionsCleaner(dao, points, scheduler)

        cleaner.onSessionEnded(SessionEndReason.Expired("x"))
        assertEquals(1, dao.observeForOperator(1).first().size)
        assertEquals("los puntos esperan al mismo operador", 1, points.observeCount(1).first())
        assertEquals(WorkInfo.State.ENQUEUED, work().single().state)

        cleaner.onSessionEnded(SessionEndReason.LoggedOut)
        assertTrue(dao.observeForOperator(1).first().isEmpty())
        assertEquals(0, points.observeCount(1).first())
        assertEquals(null, points.observeOdometerKm(252).first())
        assertEquals(WorkInfo.State.CANCELLED, work().single().state)
    }
}
