package jsapps.qr.lector.feature.trips.data.mapper

import jsapps.qr.lector.core.common.GeoPoint
import jsapps.qr.lector.core.common.ServerTime
import jsapps.qr.lector.core.database.entity.StopEntity
import jsapps.qr.lector.core.database.entity.TripEntity
import jsapps.qr.lector.core.database.entity.TripWithStops
import jsapps.qr.lector.feature.trips.data.remote.dto.TripDto
import jsapps.qr.lector.feature.trips.domain.Trip
import jsapps.qr.lector.feature.trips.domain.TripStatus
import jsapps.qr.lector.feature.trips.domain.TripStop
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeParseException

private val routeSerializer = ListSerializer(ListSerializer(Double.serializer()))

fun TripDto.toEntity(fetchedAt: Long, json: Json) = TripEntity(
    id = id,
    date = date,
    statusKey = statusKey,
    statusName = statusName?.takeIf { it.isNotBlank() } ?: statusKey,
    unconfirmed = unconfirmed == true,
    routeId = routeId,
    routeName = routeName,
    clientName = clientName,
    type = type,
    unitId = unitId,
    unitName = unitName,
    plates = plates,
    scheduledStart = scheduledStart,
    scheduledEnd = scheduledEnd,
    confirmedAt = confirmedAt,
    routeStartedAt = routeStartedAt,
    startedAt = startedAt,
    finishedAt = finishedAt,
    reportedPassengers = reportedPassengers,
    traveledKm = traveledKm,
    plannedKm = plannedKm,
    plannedDurationMinutes = plannedDurationMinutes,
    routeJson = route?.let { json.encodeToString(routeSerializer, it) },
    fetchedAt = fetchedAt,
)

fun TripDto.toStopEntities(): List<StopEntity> = stops.orEmpty().distinctBy { it.id }.map { stop ->
    StopEntity(
        tripId = id,
        id = stop.id,
        order = stop.order,
        name = stop.name,
        reference = stop.reference,
        lat = stop.lat,
        lng = stop.lng,
        estimatedTime = stop.estimatedTime,
        arrivedAt = stop.arrivedAt,
    )
}

/** null si la fila no tiene una fecha válida (no debería pasar: el servidor siempre manda `YYYY-MM-DD`). */
fun TripWithStops.toDomain(json: Json): Trip? {
    val date = parseDate(trip.date) ?: return null
    return Trip(
        id = trip.id,
        date = date,
        status = TripStatus.fromWire(trip.statusKey),
        statusName = trip.statusName.takeIf { it.isNotBlank() },
        unconfirmed = trip.unconfirmed,
        routeId = trip.routeId,
        routeName = trip.routeName,
        clientName = trip.clientName,
        type = trip.type,
        unitId = trip.unitId,
        unitName = trip.unitName,
        plates = trip.plates,
        scheduledStart = ServerTime.parseLocal(trip.scheduledStart),
        scheduledEnd = ServerTime.parseLocal(trip.scheduledEnd),
        confirmedAt = ServerTime.parseLocal(trip.confirmedAt),
        routeStartedAt = ServerTime.parseLocal(trip.routeStartedAt),
        startedAt = ServerTime.parseLocal(trip.startedAt),
        finishedAt = ServerTime.parseLocal(trip.finishedAt),
        reportedPassengers = trip.reportedPassengers,
        traveledKm = trip.traveledKm,
        plannedKm = trip.plannedKm,
        plannedDurationMinutes = trip.plannedDurationMinutes,
        route = parseRoute(trip.routeJson, json),
        stops = stops.sortedWith(compareBy({ it.order }, { it.id })).map { it.toDomain() },
        fetchedAt = Instant.ofEpochMilli(trip.fetchedAt),
    )
}

private fun StopEntity.toDomain() = TripStop(
    id = id,
    order = order,
    name = name,
    reference = reference,
    location = GeoPoint(lat, lng),
    estimatedTime = parseTime(estimatedTime),
    arrivedAt = ServerTime.parseLocal(arrivedAt),
)

private fun parseRoute(routeJson: String?, json: Json): List<GeoPoint> {
    if (routeJson.isNullOrBlank()) return emptyList()
    val raw = try {
        json.decodeFromString(routeSerializer, routeJson)
    } catch (_: SerializationException) {
        return emptyList()
    } catch (_: IllegalArgumentException) {
        return emptyList()
    }
    return raw.filter { it.size >= 2 }.map { GeoPoint(lat = it[0], lng = it[1]) }
}

private fun parseDate(value: String): LocalDate? = try {
    LocalDate.parse(value)
} catch (_: DateTimeParseException) {
    null
}

private fun parseTime(value: String?): LocalTime? {
    if (value.isNullOrBlank()) return null
    return try {
        LocalTime.parse(value)
    } catch (_: DateTimeParseException) {
        null
    }
}
