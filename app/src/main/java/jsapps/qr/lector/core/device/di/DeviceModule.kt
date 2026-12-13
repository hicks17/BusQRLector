package jsapps.qr.lector.core.device.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import jsapps.qr.lector.core.device.AndroidDeviceInfoProvider
import jsapps.qr.lector.core.device.DeviceInfoProvider
import jsapps.qr.lector.core.device.NetworkChanges
import jsapps.qr.lector.core.device.NetworkMonitor

@Module
@InstallIn(SingletonComponent::class)
abstract class DeviceModule {

    @Binds
    abstract fun bindDeviceInfoProvider(impl: AndroidDeviceInfoProvider): DeviceInfoProvider

    @Binds
    abstract fun bindNetworkChanges(impl: NetworkMonitor): NetworkChanges
}
