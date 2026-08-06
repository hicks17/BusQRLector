package jsapps.qr.lector.presentation.screens.services

data class ServiceCardModel(
    val id: Int,
    val routeId: Int,
    val serviceTitle: String,
    val clientUrl: String? = null,
    val clientName: String,
    val startTime: String,
    val endTime: String,
    val status: Int,
)
