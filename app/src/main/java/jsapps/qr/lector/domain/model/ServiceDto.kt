package jsapps.qr.lector.domain.model

data class ServiceDto(
    val id: Int,
    val routeId: Int,
    val routeName: String,
    val turn: String,
    val polyline: List<LatLngDto>?,
    val startTime: String,
    val endTime: String,
    val appStartTime: String? = null,
    val appEndTime: String? = null,
    val appConfirmTime: String? = null,
    val appOpenTime: String? = null,
    val appFinishTime: String? = null,
)

data class LatLngDto(val latitude: Double, val longitude: Double)
