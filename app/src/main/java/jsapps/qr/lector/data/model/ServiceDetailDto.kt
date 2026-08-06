package jsapps.qr.lector.data.model

import jsapps.qr.lector.domain.model.LatLngDto

data class ServiceDetailDto(
    val id: Int,
    val routeId: Int,
    val routeName: String,
    val status: String,
    val turn: String,
    val polyline: List<LatLngDto>? = null,
    val startTime: String,
    val endTime: String,
    val passengersCount: Int,
    val serviceType: String,
    val appStartTime: String? = null,
    val appEndTime: String? = null,
    val appConfirmTime: String? = null,
    val appOpenTime: String? = null,
    val appFinishTime: String? = null,

)
