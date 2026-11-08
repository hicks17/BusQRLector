package jsapps.qr.lector.domain.model

import org.maplibre.android.geometry.LatLng

data class Service(
    val id: Int,
    val routeId: Int,
    val routeName: String,
    val turn: String,
    val polyline: List<LatLng>?,
    val startTime: String,
    val endTime: String,
    val appStartTime: String? = null,
    val appEndTime: String? = null,
    val appConfirmTime: String? = null,
    val appOpenTime: String? = null,
    val appFinishTime: String? = null,
    val isConfirmed: Boolean = false,
    val status: String = "Servicio programado",
    val passengersCount: Int,
    val serviceType: String,
    val stops: List<Stop> = emptyList()
)