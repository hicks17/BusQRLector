package jsapps.qr.lector.domain.model

data class UserData(
    val userId: Int? = null,
    val driverId: Int? = null,
    val unitId: Int? = null,
    val name: String? = null,
    val jwt: String? = null,
    val darkMode: Boolean = false,
    val clientId: Int? = null,
    val clientName: String? = null,
    val avatarUrl: String? = null,
    val companyUrl: String? = null
) {
    val isLoggedIn: Boolean get() = !jwt.isNullOrBlank()
}
