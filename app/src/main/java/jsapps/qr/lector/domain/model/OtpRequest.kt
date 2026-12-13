package jsapps.qr.lector.domain.model

data class OtpRequest(
    val requestId: String,
    val expiresIn: Int
)
