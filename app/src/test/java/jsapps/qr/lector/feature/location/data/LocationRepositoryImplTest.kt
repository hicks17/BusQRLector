package jsapps.qr.lector.feature.location.data

import android.app.Application
import jsapps.qr.lector.core.database.entity.LocationPointEntity
import jsapps.qr.lector.feature.location.domain.LocationPoint
import jsapps.qr.lector.testing.MutableClock
import jsapps.qr.lector.testing.TestEnvironment
import jsapps.qr.lector.testing.inMemoryDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class LocationRepositoryImplTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val db = inMemoryDatabase()
    private val t0 = Instant.parse("2026-11-04T16:00:00Z")

    @After
    fun tearDown() {
        db.close()
        scope.cancel()
    }

    private fun point(seconds: Long, lat: Double) = LocationPoint(
        lat = lat, lng = -100.3611, speedKmh = 30.0, bearing = null, accuracyMeters = 5.0, battery = 70,
        recordedAt = t0.plusSeconds(seconds),
    )

    private fun repository(env: TestEnvironment) =
        LocationRepositoryImpl(db, db.locationPointDao(), env.sessionManager, MutableClock(t0))

    @Test
    fun `each point is queued and adds its segment to every trip started at that moment`() = runBlocking {
        val env = TestEnvironment(scope, tmp.root).apply { login() }
        val repository = repository(env)

        repository.record(point(0, 25.7466), setOf(7))
        repository.record(point(300, 25.7266), setOf(7, 252))
        repository.record(point(600, 25.7066), setOf(252))

        assertEquals(3, repository.observePendingPointCount().first())
        assertEquals(2.22, repository.observeTripGpsKm(7).first()!!, 0.01)
        assertEquals("252 empezó a contar en el segundo punto", 2.22, repository.observeTripGpsKm(252).first()!!, 0.01)
        assertNull(repository.observeTripGpsKm(1).first())
    }

    @Test
    fun `a repeated point is not queued twice nor counted twice`() = runBlocking {
        val env = TestEnvironment(scope, tmp.root).apply { login() }
        val repository = repository(env)

        repository.record(point(0, 25.7466), setOf(7))
        repository.record(point(300, 25.7266), setOf(7))
        repository.record(point(300, 25.7266), setOf(7))

        assertEquals(2, repository.observePendingPointCount().first())
        assertEquals(2.22, repository.observeTripGpsKm(7).first()!!, 0.01)
    }

    @Test
    fun `without a session nothing is recorded`() = runBlocking {
        val env = TestEnvironment(scope, tmp.root)
        val repository = repository(env)

        repository.record(point(0, 25.7466), setOf(7))

        assertEquals(0, db.locationPointDao().observeCount(1).first())
    }

    @Test
    fun `the queue keeps only the newest points over the safety limit`() = runBlocking {
        val dao = db.locationPointDao()
        repeat(5) { i ->
            dao.insert(LocationPointEntity(operatorId = 1, lat = 25.0, lng = -100.0, speedKmh = null, bearing = null,
                accuracyMeters = null, battery = null, recordedAt = i.toLong(), createdAt = 0))
        }

        assertEquals(2, dao.trimTo(3))

        assertEquals(listOf(2L, 3L, 4L), dao.oldest(1, 10).map { it.recordedAt })
    }
}
