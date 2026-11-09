package jsapps.qr.lector.feature.device.domain

import java.time.Clock
import java.time.Duration
import java.time.Instant

/**
 * "Deduplicar por id; responder una sola vez" (§8). Un comando entregado se repite en cada latido, lote de puntos y
 * conexión del socket hasta que se responde o expira (90 s), así que llega varias veces mientras se busca la ubicación.
 *
 * Vive en memoria: el servidor nunca vuelve a entregar un comando ya respondido, así que tras reiniciar el proceso no
 * hay nada que recordar.
 */
class CommandDeduplicator(
    private val clock: Clock,
    private val retention: Duration = DEFAULT_RETENTION,
) {
    private val inFlight = mutableSetOf<Long>()
    private val finished = LinkedHashMap<Long, Instant>()

    /** true si hay que atender el comando; false si ya se está atendiendo o ya quedó resuelto. */
    @Synchronized
    fun tryStart(id: Long): Boolean {
        prune()
        if (id in inFlight || id in finished) return false
        inFlight += id
        return true
    }

    /**
     * [resolved] = no hay que volver a intentarlo (respondido, no disponible o inválido). Con false (sin red, 5xx) se
     * vuelve a intentar si el servidor lo entrega otra vez antes de que expire.
     */
    @Synchronized
    fun finish(id: Long, resolved: Boolean) {
        inFlight -= id
        if (resolved) finished[id] = clock.instant()
    }

    /** Tipos desconocidos: se ignoran sin contestar y sin volver a procesarlos (§4). */
    @Synchronized
    fun ignore(id: Long) {
        if (id !in inFlight) finished.putIfAbsent(id, clock.instant())
    }

    private fun prune() {
        val limit = clock.instant().minus(retention)
        val iterator = finished.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (entry.value.isBefore(limit) || finished.size > MAX_REMEMBERED) iterator.remove() else break
        }
    }

    companion object {
        val DEFAULT_RETENTION: Duration = Duration.ofHours(6)
        private const val MAX_REMEMBERED = 500
    }
}
