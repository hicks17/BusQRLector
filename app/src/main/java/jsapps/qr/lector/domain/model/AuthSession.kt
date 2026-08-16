package jsapps.qr.lector.domain.model

data class AuthSession(
    val token: String,
    val userId: Int,
    val userName: String,
    val driverId: Int,
    val unitId: Int? = null,
    val clientId: Int? = null,
    val clientName: String? = null
)
