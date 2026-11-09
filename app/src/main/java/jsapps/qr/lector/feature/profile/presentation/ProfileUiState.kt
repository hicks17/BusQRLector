package jsapps.qr.lector.feature.profile.presentation

import jsapps.qr.lector.core.device.DeviceStatus
import jsapps.qr.lector.core.ui.UiText
import jsapps.qr.lector.feature.location.presentation.permissions.ManufacturerGuide
import java.time.ZonedDateTime

data class ProfileUiState(
    // Del login (sin red también) y de GET /app/yo cuando hay red.
    val operatorName: String? = null,
    val employeeNumber: String? = null,
    val companyName: String? = null,
    val unitName: String? = null,
    val plates: String? = null,
    val lastHeartbeat: ZonedDateTime? = null,
    val isRefreshing: Boolean = false,
    val profileError: UiText? = null,
    // Del teléfono.
    val appVersion: String = "",
    val deviceId: String? = null,
    /** Solo en builds de desarrollo (§4.7). */
    val serverUrl: String? = null,
    val device: DeviceStatus = DeviceStatus(),
    val batteryGuide: ManufacturerGuide = ManufacturerGuide.OTHER,
    val pendingData: Int = 0,
    // De la pantalla.
    val showBatteryGuide: Boolean = false,
    val showLogoutDialog: Boolean = false,
    val isLoggingOut: Boolean = false,
) {
    val unitLabel: String? get() = listOfNotNull(unitName, plates).joinToString(" · ").ifBlank { null }

    /** "device_id abreviado" (§4.7): lo suficiente para identificarlo con soporte. */
    val deviceIdShort: String? get() = deviceId?.take(DEVICE_ID_PREFIX)

    val permissionChecks: List<PermissionCheck>
        get() = listOf(
            PermissionCheck(PermissionCheck.Kind.PRECISE_LOCATION, device.fineLocation),
            PermissionCheck(PermissionCheck.Kind.BACKGROUND_LOCATION, device.backgroundLocation),
            PermissionCheck(PermissionCheck.Kind.GPS, device.locationEnabled),
            PermissionCheck(PermissionCheck.Kind.NOTIFICATIONS, device.notificationsEnabled),
            PermissionCheck(PermissionCheck.Kind.BATTERY, device.ignoringBatteryOptimizations),
        )

    val missingPermissions: Int get() = permissionChecks.count { !it.ok }

    private companion object {
        const val DEVICE_ID_PREFIX = 8
    }
}

data class PermissionCheck(val kind: Kind, val ok: Boolean) {
    enum class Kind { PRECISE_LOCATION, BACKGROUND_LOCATION, GPS, NOTIFICATIONS, BATTERY }
}
