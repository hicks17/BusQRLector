package jsapps.qr.lector.feature.location.presentation.permissions

import android.os.Build
import jsapps.qr.lector.core.device.DeviceStatus

/** Orden de §6.3; el aviso destacado va justo antes de pedir ubicación, como lo exige Google Play. */
enum class PermissionStep { NOTIFICATIONS, DISCLOSURE, LOCATION, BACKGROUND_LOCATION, BATTERY, SUMMARY }

object PermissionSteps {

    /**
     * Siguiente paso pendiente. [skipped] son los que el operador dejó para después o negó en esta pasada (el asistente
     * avanza; el indicador rojo los vuelve a ofrecer). Declinar el aviso salta ubicación y segundo plano.
     */
    fun next(
        status: DeviceStatus,
        disclosureAccepted: Boolean,
        skipped: Set<PermissionStep>,
        sdkInt: Int = Build.VERSION.SDK_INT,
    ): PermissionStep {
        val needsNotifications = !status.notificationsEnabled && PermissionStep.NOTIFICATIONS !in skipped
        val needsLocation = !status.fineLocation && PermissionStep.LOCATION !in skipped
        val needsBackground = status.hasForegroundLocation && !status.backgroundLocation &&
            sdkInt >= Build.VERSION_CODES.Q && PermissionStep.BACKGROUND_LOCATION !in skipped
        val needsBattery = !status.ignoringBatteryOptimizations && PermissionStep.BATTERY !in skipped
        val disclosureDeclined = PermissionStep.DISCLOSURE in skipped
        return when {
            needsNotifications -> PermissionStep.NOTIFICATIONS
            (needsLocation || needsBackground) && !disclosureAccepted && !disclosureDeclined -> PermissionStep.DISCLOSURE
            needsLocation && disclosureAccepted -> PermissionStep.LOCATION
            needsBackground && disclosureAccepted -> PermissionStep.BACKGROUND_LOCATION
            needsBattery -> PermissionStep.BATTERY
            else -> PermissionStep.SUMMARY
        }
    }
}
