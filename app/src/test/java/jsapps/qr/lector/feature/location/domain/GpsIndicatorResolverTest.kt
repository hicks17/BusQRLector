package jsapps.qr.lector.feature.location.domain

import jsapps.qr.lector.core.device.DeviceStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class GpsIndicatorResolverTest {

    private val allGood = DeviceStatus(
        fineLocation = true, coarseLocation = true, backgroundLocation = true, notificationsEnabled = true,
        locationEnabled = true, ignoringBatteryOptimizations = true,
    )
    private val running = TrackingStatus(serviceRunning = true)

    private fun resolve(
        device: DeviceStatus = allGood,
        active: Boolean = true,
        tracking: TrackingStatus = running,
        online: Boolean = true,
        queued: Int = 0,
        clockSkewed: Boolean = false,
    ) = GpsIndicatorResolver.resolve(device, active, tracking, online, queued, clockSkewed)

    @Test
    fun `green when the service runs, permissions are ok and the last upload worked`() {
        assertEquals(GpsIndicator.Sending, resolve())
    }

    @Test
    fun `yellow with the queued points without network or after a failed upload`() {
        assertEquals(GpsIndicator.Queued(37), resolve(online = false, queued = 37))
        assertEquals(GpsIndicator.Queued(5), resolve(tracking = running.copy(lastUploadFailed = true), queued = 5))
    }

    @Test
    fun `grey outside a trip`() {
        assertEquals(GpsIndicator.Paused, resolve(active = false, tracking = TrackingStatus()))
    }

    @Test
    fun `red reasons follow their priority and show even outside a trip`() {
        fun reason(device: DeviceStatus) = (resolve(device = device, active = false) as GpsIndicator.Problem).reason
        assertEquals(GpsIndicator.Reason.LOCATION_PERMISSION, reason(allGood.copy(fineLocation = false, locationEnabled = false)))
        assertEquals("solo aproximada no sirve", GpsIndicator.Reason.LOCATION_PERMISSION, reason(allGood.copy(fineLocation = false)))
        assertEquals(GpsIndicator.Reason.GPS_OFF, reason(allGood.copy(locationEnabled = false, backgroundLocation = false)))
        assertEquals(GpsIndicator.Reason.BACKGROUND_PERMISSION, reason(allGood.copy(backgroundLocation = false, notificationsEnabled = false)))
        assertEquals(GpsIndicator.Reason.NOTIFICATIONS, reason(allGood.copy(notificationsEnabled = false, ignoringBatteryOptimizations = false)))
        assertEquals(GpsIndicator.Reason.BATTERY_OPTIMIZATION, reason(allGood.copy(ignoringBatteryOptimizations = false)))
    }

    @Test
    fun `a skewed phone clock is red after GPS problems and before the remaining permissions`() {
        val clock = GpsIndicator.Problem(GpsIndicator.Reason.CLOCK_SKEW)
        assertEquals(clock, resolve(clockSkewed = true, active = false))
        assertEquals(clock, resolve(device = allGood.copy(backgroundLocation = false), clockSkewed = true))
        assertEquals(
            GpsIndicator.Problem(GpsIndicator.Reason.GPS_OFF),
            resolve(device = allGood.copy(locationEnabled = false), clockSkewed = true),
        )
    }

    @Test
    fun `an active trip without the service running is red`() {
        assertEquals(
            GpsIndicator.Problem(GpsIndicator.Reason.SERVICE_STOPPED),
            resolve(tracking = TrackingStatus(serviceRunning = false)),
        )
    }
}
