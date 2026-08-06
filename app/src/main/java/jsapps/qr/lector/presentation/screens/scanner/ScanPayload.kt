package jsapps.qr.lector.presentation.screens.scanner

data class ScanPayload(
    val qrCode: String,
    val serviceId: String,
    val latitude: Double,
    val longitude: Double,
)