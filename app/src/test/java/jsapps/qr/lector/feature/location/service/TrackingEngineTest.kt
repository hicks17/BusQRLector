package jsapps.qr.lector.feature.location.service

import jsapps.qr.lector.core.session.TrackingConfig
import jsapps.qr.lector.feature.location.data.TrackingStatusStore
import jsapps.qr.lector.feature.location.domain.LocationRequestSpec
import jsapps.qr.lector.feature.location.domain.LocationSource
import jsapps.qr.lector.feature.location.domain.RawFix
import jsapps.qr.lector.feature.location.domain.TrackingMode
import jsapps.qr.lector.testing.FakeLocationRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class TrackingEngineTest {

    private class FakeSource : LocationSource {
        val requests = mutableListOf<LocationRequestSpec>()
        val fixes = MutableSharedFlow<RawFix>(extraBufferCapacity = 16)
        override fun updates(spec: LocationRequestSpec): Flow<RawFix> = flow {
            requests += spec
            emitAll(fixes)
        }
    }

    private val t0 = Instant.parse("2026-11-04T16:00:00Z").toEpochMilli()
    private val config = TrackingConfig(500, 50, 10, 60, 15, 60)
    private val source = FakeSource()
    private val repository = FakeLocationRepository()
    private val status = TrackingStatusStore()

    private fun TestScope.clock() = object : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
        override fun instant(): Instant = Instant.ofEpochMilli(t0 + testScheduler.currentTime)
    }

    private fun TestScope.fix(accuracy: Float = 5f, speedMps: Float = 0f) = RawFix(
        lat = 25.7466, lng = -100.3611, accuracyMeters = accuracy, speedMetersPerSecond = speedMps,
        bearingDegrees = null, timeMillis = t0 + testScheduler.currentTime,
    )

    private fun TestScope.engine() = TrackingEngine(source, repository, status, { 81 }, clock())

    @Test
    fun `accepted points are queued with the trips started at that moment`() = runTest {
        val activeTrips = MutableStateFlow(setOf(7L))
        val job = launch { engine().run(config, activeTrips) }
        runCurrent()

        source.fixes.emit(fix(accuracy = 8f))
        source.fixes.emit(fix(accuracy = 80f))
        runCurrent()
        activeTrips.value = setOf(7L, 252L)
        source.fixes.emit(fix(accuracy = 3f))
        runCurrent()

        assertEquals("el de 80 m no se encola", 2, repository.recorded.size)
        assertEquals(setOf(7L), repository.recorded[0].activeTripIds)
        assertEquals(setOf(7L, 252L), repository.recorded[1].activeTripIds)
        assertEquals(81, repository.recorded[0].point.battery)
        assertEquals(25.7466, status.status.value.lastFix!!.lat, 0.0)
        job.cancel()
    }

    @Test
    fun `two minutes without movement switch to the stopped request and a fast point switches back`() = runTest {
        val job = launch { engine().run(config, MutableStateFlow(setOf(7L))) }
        runCurrent()
        assertEquals(TrackingMode.MOVING, source.requests.single().mode)

        advanceTimeBy(150_000)
        runCurrent()

        assertEquals(TrackingMode.STOPPED, source.requests.last().mode)
        assertEquals(60_000, source.requests.last().intervalMillis)
        assertEquals(TrackingMode.STOPPED, status.status.value.mode)

        source.fixes.emit(fix(speedMps = 5f))
        runCurrent()

        assertEquals(TrackingMode.MOVING, source.requests.last().mode)
        assertEquals(3, source.requests.size)
        job.cancel()
    }
}
