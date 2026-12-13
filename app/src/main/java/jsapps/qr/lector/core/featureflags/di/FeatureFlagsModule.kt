package jsapps.qr.lector.core.featureflags.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import jsapps.qr.lector.core.featureflags.data.FeatureFlagsImpl
import jsapps.qr.lector.core.featureflags.domain.FeatureFlags

@Module
@InstallIn(SingletonComponent::class)
abstract class FeatureFlagsModule {

    @Binds
    abstract fun bindFeatureFlags(impl: FeatureFlagsImpl): FeatureFlags
}
