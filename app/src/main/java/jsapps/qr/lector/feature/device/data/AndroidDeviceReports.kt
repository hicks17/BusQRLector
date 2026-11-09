package jsapps.qr.lector.feature.device.data

import jsapps.qr.lector.core.device.DeviceInfoProvider
import jsapps.qr.lector.core.device.DeviceStatusReader
import jsapps.qr.lector.core.device.NetworkTypeReader
import jsapps.qr.lector.feature.device.domain.CommandAnswer
import jsapps.qr.lector.feature.device.domain.DeviceReports
import jsapps.qr.lector.feature.device.domain.HeartbeatReport
import jsapps.qr.lector.feature.device.domain.PingFix
import javax.inject.Inject

class AndroidDeviceReports @Inject constructor(
    private val deviceStatusReader: DeviceStatusReader,
    private val networkTypeReader: NetworkTypeReader,
    private val deviceInfoProvider: DeviceInfoProvider,
) : DeviceReports {

    override fun heartbeat(): HeartbeatReport {
        val status = deviceStatusReader.refresh()
        return HeartbeatReport(
            battery = status.batteryLevel,
            charging = status.charging,
            gpsActive = status.locationEnabled,
            backgroundLocationAllowed = status.backgroundLocation,
            network = networkTypeReader.current(),
            appVersion = deviceInfoProvider.get().appVersion,
        )
    }

    override fun commandAnswer(location: PingFix?): CommandAnswer {
        val status = deviceStatusReader.refresh()
        return CommandAnswer(
            location = location,
            battery = status.batteryLevel,
            gpsActive = status.locationEnabled,
            network = networkTypeReader.current(),
            appVersion = deviceInfoProvider.get().appVersion,
        )
    }
}
