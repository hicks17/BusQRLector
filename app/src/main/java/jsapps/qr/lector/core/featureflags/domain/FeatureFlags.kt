package jsapps.qr.lector.core.featureflags.domain

import kotlinx.coroutines.flow.Flow

interface FeatureFlags {
    /** Valor efectivo de [flag]; vuelve a emitir si el servidor lo cambia mientras la app está abierta. */
    fun observe(flag: FeatureFlag): Flow<Boolean>
}
