package jsapps.qr.lector.core.featureflags.data

import jsapps.qr.lector.core.featureflags.domain.FeatureFlag
import jsapps.qr.lector.core.featureflags.domain.FeatureFlagResolver
import jsapps.qr.lector.core.featureflags.domain.FeatureFlags
import jsapps.qr.lector.core.session.SecureStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Lee la última info de la empresa guardada con la sesión: sin red valen los últimos valores recibidos. */
class FeatureFlagsImpl @Inject constructor(
    private val secureStore: SecureStore,
) : FeatureFlags {

    override fun observe(flag: FeatureFlag): Flow<Boolean> =
        secureStore.company.map { FeatureFlagResolver.resolve(flag, it) }.distinctUntilChanged()
}
