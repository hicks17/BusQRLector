package jsapps.qr.lector.core.session

/**
 * Se ejecuta al cerrar la sesión (logout o 401). Cada fase registra el suyo con `@IntoSet`:
 * detener el servicio de ubicación, cancelar trabajos, borrar cachés y colas.
 */
fun interface SessionEndListener {
    suspend fun onSessionEnded(reason: SessionEndReason)
}

sealed interface SessionEndReason {
    data object LoggedOut : SessionEndReason
    data class Expired(val serverMessage: String?) : SessionEndReason
}

/** Se ejecuta en segundo plano después de un login exitoso (p. ej. recargar catálogos). No bloquea la navegación. */
fun interface SessionStartListener {
    suspend fun onSessionStarted(session: Session)
}
