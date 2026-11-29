package jsapps.qr.lector.testing

import jsapps.qr.lector.core.featureflags.domain.FeatureFlag
import jsapps.qr.lector.core.featureflags.domain.FeatureFlags
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeFeatureFlags : FeatureFlags {
    val values = MutableStateFlow(FeatureFlag.entries.associateWith { it.default })

    fun set(flag: FeatureFlag, enabled: Boolean) {
        values.value = values.value + (flag to enabled)
    }

    override fun observe(flag: FeatureFlag): Flow<Boolean> = values.map { it.getValue(flag) }
}
