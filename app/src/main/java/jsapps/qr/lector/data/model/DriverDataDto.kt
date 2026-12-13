package jsapps.qr.lector.data.model

data class DriverDataDto(
    val driverId: Int,
    val name: String,
    val unitId: Int? = null,
    val clientId: Int? = null,
    val clientName: String? = null,
    val avatarUrl: String? = null,
    val companyUrl: String? = null
)
