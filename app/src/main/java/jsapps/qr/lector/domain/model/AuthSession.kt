package jsapps.qr.lector.domain.model

data class AuthSession(
    val token: String,
    val userId: Int,
    val userName: String
)
