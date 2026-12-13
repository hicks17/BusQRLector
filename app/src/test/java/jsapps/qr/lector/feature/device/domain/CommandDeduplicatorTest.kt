package jsapps.qr.lector.feature.device.domain

import jsapps.qr.lector.testing.MutableClock
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class CommandDeduplicatorTest {

    private val clock = MutableClock(Instant.parse("2026-11-04T16:20:00Z"))
    private val dedupe = CommandDeduplicator(clock, retention = Duration.ofHours(6))

    @Test
    fun `a command delivered again while it is being answered is skipped`() {
        assertTrue(dedupe.tryStart(42))
        assertFalse(dedupe.tryStart(42))
    }

    @Test
    fun `once answered it is never answered again`() {
        dedupe.tryStart(42)
        dedupe.finish(42, resolved = true)

        assertFalse(dedupe.tryStart(42))
    }

    @Test
    fun `a failed answer can be retried when the server delivers it again`() {
        dedupe.tryStart(42)
        dedupe.finish(42, resolved = false)

        assertTrue(dedupe.tryStart(42))
    }

    @Test
    fun `ignored commands are not processed later`() {
        dedupe.ignore(7)

        assertFalse(dedupe.tryStart(7))
    }

    @Test
    fun `answered ids are forgotten after the retention window`() {
        dedupe.tryStart(42)
        dedupe.finish(42, resolved = true)

        clock.instant = clock.instant.plus(Duration.ofHours(6)).plusSeconds(1)

        assertTrue(dedupe.tryStart(42))
    }

    @Test
    fun `different ids are independent`() {
        assertTrue(dedupe.tryStart(1))
        assertTrue(dedupe.tryStart(2))
    }
}
