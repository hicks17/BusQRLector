package jsapps.qr.lector.feature.device.domain

import jsapps.qr.lector.feature.device.data.ClockSkewMonitor
import jsapps.qr.lector.testing.FakeMonotonicClock
import jsapps.qr.lector.testing.MutableClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class ClockSkewTest {

    private val server = Instant.parse("2026-11-04T16:20:00Z")

    @Test
    fun `skew is the phone clock minus the server clock advanced by the elapsed time`() {
        val reference = ServerClockReference(serverEpochMillis = server.toEpochMilli(), elapsedMillis = 10_000)

        // 30 s después de la medición el teléfono marca 16:23:30: va 3 min adelantado.
        val skew = ClockSkew.of(
            deviceNowMillis = server.plusSeconds(210).toEpochMilli(),
            reference = reference,
            elapsedNowMillis = 40_000,
        )

        assertEquals(3.minutes, skew)
    }

    @Test
    fun `more than two minutes either way is skewed`() {
        assertFalse(ClockSkew.isSkewed(null))
        assertFalse(ClockSkew.isSkewed(2.minutes))
        assertFalse(ClockSkew.isSkewed(-(2.minutes)))
        assertTrue(ClockSkew.isSkewed(2.minutes + 1.seconds))
        assertTrue(ClockSkew.isSkewed(-(5.minutes)))
    }

    @Test
    fun `the monitor uses the request midpoint and follows a manual clock fix`() {
        val wall = MutableClock(server.plusSeconds(300))
        val monotonic = FakeMonotonicClock(millis = 50_000)
        val monitor = ClockSkewMonitor(wall, monotonic)
        assertNull(monitor.skew.value)

        monitor.onServerTime(server, measuredAtElapsed = 50_000)
        assertEquals(5.minutes, monitor.skew.value)

        // El operador corrige la hora en Ajustes: ACTION_TIME_CHANGED → recompute, sin otro latido.
        monotonic.millis = 60_000
        wall.instant = server.plusSeconds(10)
        monitor.recompute()

        assertEquals(0.seconds, monitor.skew.value)
    }
}
