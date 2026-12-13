package jsapps.qr.lector.feature.device.domain

import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/**
 * `hora_servidor` anclada al reloj monotónico del teléfono. Con ella el desfase se recalcula sin volver a preguntar al
 * servidor: si el usuario corrige la fecha y hora, el aviso desaparece al instante.
 */
data class ServerClockReference(
    val serverEpochMillis: Long,
    val elapsedMillis: Long,
)

object ClockSkew {

    /** "Reloj desfasado (> 2 min)": el servidor descarta los puntos con fecha más de 2 min en el futuro (§7). */
    val THRESHOLD: Duration = 2.minutes

    /** Positivo = el teléfono va adelantado. */
    fun of(deviceNowMillis: Long, reference: ServerClockReference, elapsedNowMillis: Long): Duration {
        val serverNow = reference.serverEpochMillis + (elapsedNowMillis - reference.elapsedMillis)
        return (deviceNowMillis - serverNow).milliseconds
    }

    fun isSkewed(skew: Duration?): Boolean = skew != null && abs(skew.inWholeMilliseconds) > THRESHOLD.inWholeMilliseconds
}
