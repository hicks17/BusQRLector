package jsapps.qr.lector.feature.trips.domain

/** Envío de la cola al servidor. Lo implementa la capa de trabajo en segundo plano (`work/SyncScheduler`). */
interface TripSync {

    /** Intenta enviar ya; si no se puede, deja programado el reintento con backoff. */
    fun requestSync()

    /** Envía lo que se pueda y espera el resultado (p. ej. antes de cerrar sesión). */
    suspend fun flushNow()
}
