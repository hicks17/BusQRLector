package jsapps.qr.lector.feature.device.data

import jsapps.qr.lector.core.commands.RemoteCommand
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.feature.device.domain.HeartbeatAck
import jsapps.qr.lector.testing.FakeDeviceReports
import jsapps.qr.lector.testing.FakeDeviceRepository
import jsapps.qr.lector.testing.FakeMonotonicClock
import jsapps.qr.lector.testing.MutableClock
import jsapps.qr.lector.testing.TestEnvironment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Duration.Companion.minutes

class HeartbeatSenderTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val serverTime = Instant.parse("2026-11-04T16:20:00Z")
    private val repository = FakeDeviceRepository()
    private val reports = FakeDeviceReports()
    private val monotonic = FakeMonotonicClock(millis = 1_000_000)
    private val wall = MutableClock(serverTime)
    private val clockSkew = ClockSkewMonitor(wall, monotonic)
    private val submitted = CopyOnWriteArrayList<RemoteCommand>()
    private lateinit var env: TestEnvironment
    private lateinit var sender: HeartbeatSender

    @After
    fun tearDown() {
        scope.cancel()
    }

    private fun test(loggedIn: Boolean = true, block: suspend () -> Unit) = runBlocking {
        env = TestEnvironment(scope, tmp.root)
        if (loggedIn) env.login()
        sender = HeartbeatSender(repository, reports, env.sessionManager, clockSkew, { submitted += it }, monotonic)
        withTimeout(15_000) { block() }
    }

    @Test
    fun `sends the device state and hands the returned commands over`() = test {
        repository.heartbeatResult = AppResult.Success(HeartbeatAck(serverTime, listOf(RemoteCommand(42, "ping"))))

        assertTrue(sender.sendNow())

        assertEquals(listOf(reports.heartbeat), repository.heartbeats)
        assertEquals(listOf(RemoteCommand(42, "ping")), submitted)
    }

    @Test
    fun `clock skew is measured against the middle of the request`() = test {
        repository.heartbeatResult = AppResult.Success(HeartbeatAck(serverTime, emptyList()))
        // La petición tarda 2 s: el servidor tomó su hora ≈ 1 s después de salir.
        repository.onHeartbeat = { monotonic.millis += 2_000 }
        wall.instant = serverTime.plusSeconds(1).plusSeconds(180)

        sender.sendNow()

        assertEquals(3.minutes, clockSkew.skew.value)
    }

    @Test
    fun `the periodic job does not repeat a heartbeat the service sent within the interval`() = test {
        sender.sendNow()

        monotonic.millis += 59_000
        assertFalse(sender.sendIfDue())
        assertEquals(1, repository.heartbeats.size)

        monotonic.millis += 1_000
        assertTrue(sender.sendIfDue())
        assertEquals(2, repository.heartbeats.size)
    }

    @Test
    fun `a failed heartbeat is dropped, not queued, and the next one goes out`() = test {
        repository.heartbeatResult = AppResult.Failure(DataError.NoConnection)

        assertFalse(sender.sendNow())
        assertNull(clockSkew.skew.value)

        repository.heartbeatResult = AppResult.Success(HeartbeatAck(serverTime, emptyList()))
        assertTrue(sender.sendIfDue())
        assertEquals(2, repository.heartbeats.size)
    }

    @Test
    fun `nothing is sent without a session`() = test(loggedIn = false) {
        assertFalse(sender.sendNow())
        assertTrue(repository.heartbeats.isEmpty())
    }
}
