package jsapps.qr.lector.feature.trips.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Elemento de `GET /app/viajes` (APP-OPERADOR-API.md §3.5 y §6 "Viaje"). */
@Serializable
data class TripDto(
    @SerialName("id") val id: Long,
    @SerialName("fecha") val date: String,
    @SerialName("estatus") val statusKey: String,
    @SerialName("estatus_nombre") val statusName: String? = null,
    @SerialName("desconfirmado") val unconfirmed: Boolean? = null,
    @SerialName("ruta_id") val routeId: Long? = null,
    @SerialName("ruta") val routeName: String? = null,
    @SerialName("cliente") val clientName: String? = null,
    @SerialName("tipo") val type: String? = null,
    @SerialName("unidad_id") val unitId: Long? = null,
    @SerialName("unidad") val unitName: String? = null,
    @SerialName("placas") val plates: String? = null,
    @SerialName("hora_programada_inicio") val scheduledStart: String? = null,
    @SerialName("hora_programada_fin") val scheduledEnd: String? = null,
    @SerialName("hora_confirmacion") val confirmedAt: String? = null,
    @SerialName("hora_banderazo") val routeStartedAt: String? = null,
    @SerialName("hora_inicio") val startedAt: String? = null,
    @SerialName("hora_fin") val finishedAt: String? = null,
    @SerialName("pasajeros_reportados") val reportedPassengers: Int? = null,
    @SerialName("km_recorrido") val traveledKm: Double? = null,
    /** `[[lat, lng], ...]`. */
    @SerialName("trazo") val route: List<List<Double>>? = null,
    @SerialName("kilometros") val plannedKm: Double? = null,
    @SerialName("duracion_minutos") val plannedDurationMinutes: Int? = null,
    @SerialName("paradas") val stops: List<TripStopDto>? = null,
)

@Serializable
data class TripStopDto(
    @SerialName("id") val id: Long,
    @SerialName("orden") val order: Int,
    @SerialName("nombre") val name: String? = null,
    @SerialName("referencia") val reference: String? = null,
    @SerialName("lat") val lat: Double,
    @SerialName("lng") val lng: Double,
    /** `HH:MM`. */
    @SerialName("hora_estimada") val estimatedTime: String? = null,
    /** ≠ null = parada ya registrada. */
    @SerialName("hora_llegada") val arrivedAt: String? = null,
)
