package jsapps.qr.lector.feature.trips.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import jsapps.qr.lector.core.helpers.LocationHelper
import jsapps.qr.lector.core.session.SessionEndListener
import jsapps.qr.lector.feature.trips.data.TripCacheCleaner
import jsapps.qr.lector.feature.trips.data.TripRepositoryImpl
import jsapps.qr.lector.feature.trips.data.remote.TripActionsApi
import jsapps.qr.lector.feature.trips.data.remote.TripsApi
import jsapps.qr.lector.feature.trips.domain.EventLocationProvider
import jsapps.qr.lector.feature.trips.domain.TripRepository
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class TripsModule {

    @Binds
    abstract fun bindTripRepository(impl: TripRepositoryImpl): TripRepository

    @Binds
    @IntoSet
    abstract fun bindTripCacheCleaner(impl: TripCacheCleaner): SessionEndListener

    companion object {
        @Provides
        @Singleton
        fun provideTripsApi(retrofit: Retrofit): TripsApi = retrofit.create(TripsApi::class.java)

        @Provides
        @Singleton
        fun provideTripActionsApi(retrofit: Retrofit): TripActionsApi = retrofit.create(TripActionsApi::class.java)

        @Provides
        fun provideEventLocationProvider(locationHelper: LocationHelper): EventLocationProvider =
            EventLocationProvider { locationHelper.getEventLocation() }
    }
}
