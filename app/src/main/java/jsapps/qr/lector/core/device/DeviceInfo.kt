package jsapps.qr.lector.core.device

/** Datos del celular que pide `POST /app/login` (modelo, SO y versiones). */
data class DeviceInfo(
    val model: String,
    val osName: String,
    val osVersion: String,
    val appVersion: String,
    /** Para la guía de ahorro de batería por fabricante (§6.2). */
    val manufacturer: String = "",
)
