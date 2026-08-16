package jsapps.qr.lector.data.model

data class AuthSessionDto(
    val token: String,
    val userId: Int,
    val userName: String,
    val driverId: Int,
    val unitId: Int? = null,
    val clientId: Int? = null,
    val clientName: String? = null
)
