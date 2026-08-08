package jsapps.qr.lector.data.model

data class AuthSessionDto(
    val token: String,
    val userId: Int,
    val userName: String
)
