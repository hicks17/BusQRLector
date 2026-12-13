package jsapps.qr.lector.work

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Backoff exponencial desde 30 s con tope de 5 min entre intentos (APP-OPERADOR-NATIVA.md §6.2 y §9). El de WorkManager
 * no tiene tope configurable (llega a 5 h), por eso el worker se reprograma con este retraso.
 */
object SyncBackoff {
    val INITIAL: Duration = 30.seconds
    val MAX: Duration = 5.minutes

    fun delayFor(failedAttempts: Int): Duration {
        if (failedAttempts <= 1) return INITIAL
        val exponent = (failedAttempts - 1).coerceAtMost(10)
        return (INITIAL * (1 shl exponent)).coerceAtMost(MAX)
    }
}
