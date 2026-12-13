package jsapps.qr.lector.work.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import jsapps.qr.lector.core.session.SessionEndListener
import jsapps.qr.lector.core.session.SessionStartListener
import jsapps.qr.lector.feature.trips.domain.TripSync
import jsapps.qr.lector.work.PendingActionsCleaner
import jsapps.qr.lector.work.ResumeSyncOnLogin
import jsapps.qr.lector.work.SyncScheduler

@Module
@InstallIn(SingletonComponent::class)
abstract class SyncModule {

    @Binds
    abstract fun bindTripSync(impl: SyncScheduler): TripSync

    @Binds
    @IntoSet
    abstract fun bindResumeSyncOnLogin(impl: ResumeSyncOnLogin): SessionStartListener

    @Binds
    @IntoSet
    abstract fun bindPendingActionsCleaner(impl: PendingActionsCleaner): SessionEndListener
}
