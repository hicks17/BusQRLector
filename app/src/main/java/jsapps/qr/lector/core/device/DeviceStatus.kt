package jsapps.qr.lector.core.device

/** Lo que hace falta para rastrear y lo que reporta el latido (gps_activo, permiso_segundo_plano, batería). */
data class DeviceStatus(
    val fineLocation: Boolean = false,
    val coarseLocation: Boolean = false,
    /** Android 10+; en 8–9 la ubicación en segundo plano viene con el permiso normal. */
    val backgroundLocation: Boolean = false,
    /** Android 13+ pide permiso; antes depende de que el usuario no las haya apagado. */
    val notificationsEnabled: Boolean = false,
    val locationEnabled: Boolean = false,
    val ignoringBatteryOptimizations: Boolean = false,
    val batteryLevel: Int? = null,
    val charging: Boolean? = null,
) {
    val hasForegroundLocation: Boolean get() = fineLocation || coarseLocation
}
