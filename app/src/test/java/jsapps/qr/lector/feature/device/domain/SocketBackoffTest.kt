package jsapps.qr.lector.feature.device.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

class SocketBackoffTest {

    private class FixedRandom(private val value: Double) : Random() {
        override fun nextBits(bitCount: Int): Int = 0
        override fun nextDouble(): Double = value
    }

    @Test
    fun `doubles from 2 s and stops at 60 s without jitter`() {
        val noJitter = FixedRandom(0.0)
        val delays = (0..7).map { SocketBackoff.delayFor(it, noJitter) }

        assertEquals(listOf(2, 4, 8, 16, 32, 60, 60, 60).map { it.seconds }, delays)
    }

    @Test
    fun `jitter takes up to half of the step off`() {
        assertEquals(1.seconds, SocketBackoff.delayFor(0, FixedRandom(1.0)))
        assertEquals(30.seconds, SocketBackoff.delayFor(20, FixedRandom(1.0)))
    }

    @Test
    fun `huge attempt counts do not overflow`() {
        assertEquals(60.seconds, SocketBackoff.delayFor(Int.MAX_VALUE, FixedRandom(0.0)))
    }
}
