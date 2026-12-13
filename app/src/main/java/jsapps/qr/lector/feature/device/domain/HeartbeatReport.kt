package jsapps.qr.lector.feature.device.domain

/** Cuerpo de `POST /app/latido` (§3.13): lo que la web muestra como batería, "GPS apagado" y señal. */
data class HeartbeatReport(
    val battery: Int?,
    val charging: Boolean?,
    val gpsActive: Boolean,
    val backgroundLocationAllowed: Boolean,
    val network: String,
    val appVersion: String,
)
