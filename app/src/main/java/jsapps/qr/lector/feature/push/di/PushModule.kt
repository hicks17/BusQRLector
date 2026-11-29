package jsapps.qr.lector.feature.push.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import jsapps.qr.lector.core.push.PushTokenProvider
import jsapps.qr.lector.core.session.SessionEndListener
import jsapps.qr.lector.feature.push.data.FirebasePushTokenProvider
import jsapps.qr.lector.feature.push.data.PushTokenCleaner

@Module
@InstallIn(SingletonComponent::class)
abstract class PushModule {

    @Binds
    abstract fun bindPushTokenProvider(impl: FirebasePushTokenProvider): PushTokenProvider

    @Binds
    @IntoSet
    abstract fun bindPushTokenCleaner(impl: PushTokenCleaner): SessionEndListener
}
