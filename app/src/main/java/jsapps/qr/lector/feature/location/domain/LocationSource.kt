package jsapps.qr.lector.feature.location.domain

import kotlinx.coroutines.flow.Flow

/** Proveedor de ubicación continua. Al cambiar de modo se cancela el flujo y se pide otro con la nueva petición. */
fun interface LocationSource {
    fun updates(spec: LocationRequestSpec): Flow<RawFix>
}
