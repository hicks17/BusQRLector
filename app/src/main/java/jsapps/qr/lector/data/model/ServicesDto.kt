package jsapps.qr.lector.data.model

data class ServicesDto(
    val id: Int,
    val routeId: Int,
    val routeName: String,
    val status: Int,
    val turn: String,
    val startTime: String,
    val endTime: String,
)