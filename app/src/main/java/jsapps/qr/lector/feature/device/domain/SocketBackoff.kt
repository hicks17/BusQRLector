package jsapps.qr.lector.feature.device.domain

import kotlin.math.min
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Reconexión del socket: exponencial de 2 s a 60 s con jitter (§8). El jitter toma entre la mitad y el total del
 * escalón, para que una flota que pierde la red al mismo tiempo no reconecte al mismo segundo.
 */
object SocketBackoff {
    val INITIAL: Duration = 2.seconds
    val MAX: Duration = 60.seconds

    fun delayFor(attempt: Int, random: Random = Random): Duration {
        val step = INITIAL.inWholeMilliseconds shl min(attempt.coerceAtLeast(0), MAX_SHIFT)
        val capped = min(step, MAX.inWholeMilliseconds)
        return (capped * (1.0 - JITTER * random.nextDouble())).toLong().milliseconds
    }

    private const val JITTER = 0.5
    private const val MAX_SHIFT = 10
}
