package jsapps.qr.lector.feature.device.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import jsapps.qr.lector.core.commands.RemoteCommandSink
import jsapps.qr.lector.feature.device.data.ActiveTripLocationSharing
import jsapps.qr.lector.feature.device.data.AndroidDeviceReports
import jsapps.qr.lector.feature.device.data.DeviceRepositoryImpl
import jsapps.qr.lector.feature.device.data.FusedPingLocationProvider
import jsapps.qr.lector.feature.device.data.RemoteCommandProcessor
import jsapps.qr.lector.feature.device.data.remote.DeviceApi
import jsapps.qr.lector.feature.device.data.socket.CommandSocket
import jsapps.qr.lector.feature.device.data.socket.SessionSocketEndpointProvider
import jsapps.qr.lector.feature.device.data.socket.SocketEndpointProvider
import jsapps.qr.lector.feature.device.data.socket.SocketIoCommandSocket
import jsapps.qr.lector.feature.device.domain.DeviceReports
import jsapps.qr.lector.feature.device.domain.DeviceRepository
import jsapps.qr.lector.feature.device.domain.LocationSharingPolicy
import jsapps.qr.lector.feature.device.domain.PingLocationProvider
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DeviceLinkModule {

    @Binds
    abstract fun bindDeviceRepository(impl: DeviceRepositoryImpl): DeviceRepository

    @Binds
    abstract fun bindDeviceReports(impl: AndroidDeviceReports): DeviceReports

    @Binds
    abstract fun bindPingLocationProvider(impl: FusedPingLocationProvider): PingLocationProvider

    @Binds
    abstract fun bindLocationSharingPolicy(impl: ActiveTripLocationSharing): LocationSharingPolicy

    @Binds
    abstract fun bindCommandSocket(impl: SocketIoCommandSocket): CommandSocket

    @Binds
    abstract fun bindSocketEndpointProvider(impl: SessionSocketEndpointProvider): SocketEndpointProvider

    @Binds
    abstract fun bindRemoteCommandSink(impl: RemoteCommandProcessor): RemoteCommandSink

    companion object {
        @Provides
        @Singleton
        fun provideDeviceApi(retrofit: Retrofit): DeviceApi = retrofit.create(DeviceApi::class.java)
    }
}
