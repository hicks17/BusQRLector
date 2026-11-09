package jsapps.qr.lector.feature.location.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import jsapps.qr.lector.core.device.DeviceStatusReader
import jsapps.qr.lector.feature.location.data.FusedLocationSource
import jsapps.qr.lector.feature.location.data.LocationRepositoryImpl
import jsapps.qr.lector.feature.location.data.remote.PositionsApi
import jsapps.qr.lector.feature.location.domain.LocationRepository
import jsapps.qr.lector.feature.location.domain.LocationSource
import jsapps.qr.lector.feature.location.service.BatteryLevelProvider
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class LocationModule {

    @Binds
    abstract fun bindLocationRepository(impl: LocationRepositoryImpl): LocationRepository

    @Binds
    abstract fun bindLocationSource(impl: FusedLocationSource): LocationSource

    companion object {
        @Provides
        @Singleton
        fun providePositionsApi(retrofit: Retrofit): PositionsApi = retrofit.create(PositionsApi::class.java)

        @Provides
        fun provideBatteryLevel(reader: DeviceStatusReader): BatteryLevelProvider = BatteryLevelProvider(reader::batteryLevel)
    }
}
