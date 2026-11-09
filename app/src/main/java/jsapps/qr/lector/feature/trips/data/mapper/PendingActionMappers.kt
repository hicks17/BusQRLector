package jsapps.qr.lector.feature.trips.data.mapper

import jsapps.qr.lector.core.common.ServerTime
import jsapps.qr.lector.core.database.entity.PendingActionEntity
import jsapps.qr.lector.feature.trips.data.remote.dto.FinishTripBodyDto
import jsapps.qr.lector.feature.trips.data.remote.dto.IncidentBodyDto
import jsapps.qr.lector.feature.trips.data.remote.dto.NoteBodyDto
import jsapps.qr.lector.feature.trips.data.remote.dto.TripEventBodyDto
import jsapps.qr.lector.feature.trips.domain.PendingTripAction
import jsapps.qr.lector.feature.trips.domain.TripCommand
import kotlinx.serialization.json.Json
import java.time.Instant

fun TripCommand.toEntity(operatorId: Long, tripId: Long, eventAt: Instant, createdAt: Long, json: Json): PendingActionEntity {
    val date = ServerTime.format(eventAt)
    val (type, stopId, body) = when (this) {
        TripCommand.Confirm ->
            Triple(PendingActionEntity.TYPE_CONFIRM, null, json.encodeToString(TripEventBodyDto.serializer(), TripEventBodyDto(date)))
        is TripCommand.StartRoute -> Triple(
            PendingActionEntity.TYPE_START_ROUTE,
            null,
            json.encodeToString(TripEventBodyDto.serializer(), TripEventBodyDto(date, location?.lat, location?.lng)),
        )
        is TripCommand.ArriveAtStop -> Triple(
            PendingActionEntity.TYPE_ARRIVE_STOP,
            stopId,
            json.encodeToString(TripEventBodyDto.serializer(), TripEventBodyDto(date, location?.lat, location?.lng)),
        )
        is TripCommand.Finish -> Triple(
            PendingActionEntity.TYPE_FINISH,
            null,
            json.encodeToString(FinishTripBodyDto.serializer(), FinishTripBodyDto(date, passengers, km)),
        )
        is TripCommand.AddNote -> Triple(
            PendingActionEntity.TYPE_NOTE,
            null,
            json.encodeToString(NoteBodyDto.serializer(), NoteBodyDto(text.trim())),
        )
        is TripCommand.ReportIncident -> Triple(
            PendingActionEntity.TYPE_INCIDENT,
            null,
            json.encodeToString(
                IncidentBodyDto.serializer(),
                IncidentBodyDto(
                    typeId = typeId,
                    causeId = formal?.causeId,
                    effectId = formal?.effectId,
                    comment = comment?.trim()?.takeIf { it.isNotEmpty() },
                    lat = location?.lat,
                    lng = location?.lng,
                    date = date,
                ),
            ),
        )
    }
    return PendingActionEntity(
        operatorId = operatorId,
        tripId = tripId,
        type = type,
        stopId = stopId,
        passengers = (this as? TripCommand.Finish)?.passengers,
        km = (this as? TripCommand.Finish)?.km,
        bodyJson = body,
        eventAt = eventAt.toEpochMilli(),
        state = PendingActionEntity.STATE_PENDING,
        createdAt = createdAt,
    )
}

/** null para un tipo que esta versión de la app no conoce (no debería pasar). */
fun PendingActionEntity.toDomain(): PendingTripAction? {
    val kind = when (type) {
        PendingActionEntity.TYPE_CONFIRM -> PendingTripAction.Kind.CONFIRM
        PendingActionEntity.TYPE_START_ROUTE -> PendingTripAction.Kind.START_ROUTE
        PendingActionEntity.TYPE_ARRIVE_STOP -> PendingTripAction.Kind.ARRIVE_STOP
        PendingActionEntity.TYPE_FINISH -> PendingTripAction.Kind.FINISH
        PendingActionEntity.TYPE_NOTE -> PendingTripAction.Kind.NOTE
        PendingActionEntity.TYPE_INCIDENT -> PendingTripAction.Kind.INCIDENT
        else -> return null
    }
    return PendingTripAction(
        id = id,
        tripId = tripId,
        kind = kind,
        stopId = stopId,
        passengers = passengers,
        km = km,
        eventAt = Instant.ofEpochMilli(eventAt),
        state = if (state == PendingActionEntity.STATE_REJECTED) PendingTripAction.State.REJECTED else PendingTripAction.State.PENDING,
        attempts = attempts,
        errorMessage = lastError,
        errorCode = lastErrorCode,
    )
}
