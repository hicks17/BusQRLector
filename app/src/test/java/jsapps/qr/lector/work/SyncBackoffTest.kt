package jsapps.qr.lector.work

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class SyncBackoffTest {

    @Test
    fun `exponential from 30 seconds capped at 5 minutes`() {
        assertEquals(30.seconds, SyncBackoff.delayFor(0))
        assertEquals(30.seconds, SyncBackoff.delayFor(1))
        assertEquals(60.seconds, SyncBackoff.delayFor(2))
        assertEquals(120.seconds, SyncBackoff.delayFor(3))
        assertEquals(240.seconds, SyncBackoff.delayFor(4))
        assertEquals(5.minutes, SyncBackoff.delayFor(5))
        assertEquals(5.minutes, SyncBackoff.delayFor(500))
    }
}
