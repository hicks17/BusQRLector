package jsapps.qr.lector.feature.location.presentation

import android.os.Build
import jsapps.qr.lector.core.device.DeviceStatus
import jsapps.qr.lector.feature.location.presentation.permissions.ManufacturerGuide
import jsapps.qr.lector.feature.location.presentation.permissions.PermissionStep
import jsapps.qr.lector.feature.location.presentation.permissions.PermissionSteps
import org.junit.Assert.assertEquals
import org.junit.Test

class PermissionStepsTest {

    private val nothing = DeviceStatus()
    private val sdk = Build.VERSION_CODES.UPSIDE_DOWN_CAKE

    private fun next(
        status: DeviceStatus = nothing,
        accepted: Boolean = false,
        skipped: Set<PermissionStep> = emptySet(),
        sdkInt: Int = sdk,
    ) = PermissionSteps.next(status, accepted, skipped, sdkInt)

    @Test
    fun `order is notifications, disclosure right before location, background, battery`() {
        assertEquals(PermissionStep.NOTIFICATIONS, next())
        val notified = nothing.copy(notificationsEnabled = true)
        assertEquals(PermissionStep.DISCLOSURE, next(notified))
        assertEquals(PermissionStep.LOCATION, next(notified, accepted = true))
        val located = notified.copy(fineLocation = true, coarseLocation = true)
        assertEquals(PermissionStep.BACKGROUND_LOCATION, next(located, accepted = true))
        assertEquals(PermissionStep.BATTERY, next(located.copy(backgroundLocation = true), accepted = true))
        assertEquals(
            PermissionStep.SUMMARY,
            next(located.copy(backgroundLocation = true, ignoringBatteryOptimizations = true), accepted = true),
        )
    }

    @Test
    fun `location is never requested without the disclosure`() {
        val notified = nothing.copy(notificationsEnabled = true)
        assertEquals(PermissionStep.BATTERY, next(notified, skipped = setOf(PermissionStep.DISCLOSURE)))
    }

    @Test
    fun `approximate location still asks for precise`() {
        val approximate = nothing.copy(notificationsEnabled = true, coarseLocation = true, backgroundLocation = true)
        assertEquals(PermissionStep.LOCATION, next(approximate, accepted = true))
    }

    @Test
    fun `denied or postponed steps move the wizard forward`() {
        val notified = nothing.copy(notificationsEnabled = true)
        assertEquals(
            PermissionStep.BATTERY,
            next(notified, accepted = true, skipped = setOf(PermissionStep.LOCATION)),
        )
        assertEquals(PermissionStep.DISCLOSURE, next(skipped = setOf(PermissionStep.NOTIFICATIONS)))
    }

    @Test
    fun `there is no background step before Android 10`() {
        val located = nothing.copy(notificationsEnabled = true, fineLocation = true, coarseLocation = true)
        assertEquals(PermissionStep.BATTERY, next(located, accepted = true, sdkInt = Build.VERSION_CODES.P))
    }

    @Test
    fun `manufacturer guides group brands`() {
        assertEquals(ManufacturerGuide.XIAOMI, ManufacturerGuide.from("Xiaomi"))
        assertEquals(ManufacturerGuide.XIAOMI, ManufacturerGuide.from("POCO"))
        assertEquals(ManufacturerGuide.HUAWEI, ManufacturerGuide.from("HONOR"))
        assertEquals(ManufacturerGuide.SAMSUNG, ManufacturerGuide.from("samsung"))
        assertEquals("https://dontkillmyapp.com/oneplus", ManufacturerGuide.from("OnePlus").url)
        assertEquals("https://dontkillmyapp.com", ManufacturerGuide.from("Google").url)
    }
}
