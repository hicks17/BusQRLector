package jsapps.qr.lector.core.device

import kotlinx.coroutines.flow.Flow

/** Cada red por defecto nueva (volvió la red o pasó de wifi a datos). Sin repetición al suscribirse. */
fun interface NetworkChanges {
    fun events(): Flow<Unit>
}
