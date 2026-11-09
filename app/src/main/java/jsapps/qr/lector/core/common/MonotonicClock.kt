package jsapps.qr.lector.core.common

/**
 * Milisegundos desde el arranque del teléfono (`SystemClock.elapsedRealtime`). A diferencia del reloj de pared, no
 * cambia si el usuario ajusta la fecha y hora: sirve para medir intervalos y el desfase contra el servidor.
 */
fun interface MonotonicClock {
    fun elapsedMillis(): Long
}
