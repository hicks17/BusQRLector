package jsapps.qr.lector.core.sync

/** Resultado de vaciar una cola (acciones o puntos). */
sealed interface SyncOutcome {
    data object Done : SyncOutcome

    /** Sin sesión o 401: la cola espera al siguiente login. */
    data object Paused : SyncOutcome

    /** Quedaron datos por reintentar; [attempts] son los intentos fallidos (para el backoff). */
    data class RetryLater(val attempts: Int) : SyncOutcome
}
