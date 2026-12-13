package jsapps.qr.lector.feature.trips.data

import jsapps.qr.lector.core.common.GeoPoint
import jsapps.qr.lector.core.network.NetworkJson
import jsapps.qr.lector.feature.trips.data.mapper.toDomain
import jsapps.qr.lector.feature.trips.data.mapper.toEntity
import jsapps.qr.lector.feature.trips.domain.PendingTripAction
import jsapps.qr.lector.feature.trips.domain.TripCommand
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class PendingActionMappersTest {

    private val at = Instant.parse("2026-11-04T16:06:00Z")

    private fun body(command: TripCommand) =
        command.toEntity(operatorId = 1, tripId = 252, eventAt = at, createdAt = 0, json = NetworkJson).bodyJson

    @Test
    fun `bodies follow the contract with the event time and its offset`() {
        assertEquals("""{"fecha":"2026-11-04T10:06:00-06:00"}""", body(TripCommand.Confirm))
        assertEquals(
            """{"fecha":"2026-11-04T10:06:00-06:00","lat":25.7466,"lng":-100.3611}""",
            body(TripCommand.ArriveAtStop(stopId = 31, location = GeoPoint(25.7466, -100.3611))),
        )
        assertEquals(
            """{"fecha":"2026-11-04T10:06:00-06:00","pasajeros":23,"km":18.7}""",
            body(TripCommand.Finish(passengers = 23, km = 18.7)),
        )
    }

    @Test
    fun `missing location and km are omitted, never sent as null`() {
        assertEquals("""{"fecha":"2026-11-04T10:06:00-06:00"}""", body(TripCommand.StartRoute(location = null)))
        assertEquals("""{"fecha":"2026-11-04T10:06:00-06:00","pasajeros":0}""", body(TripCommand.Finish(passengers = 0, km = null)))
    }

    @Test
    fun `entity round trips to the domain action`() {
        val entity = TripCommand.ArriveAtStop(stopId = 31, location = null)
            .toEntity(operatorId = 1, tripId = 252, eventAt = at, createdAt = 0, json = NetworkJson)

        val action = entity.toDomain()!!

        assertEquals(PendingTripAction.Kind.ARRIVE_STOP, action.kind)
        assertEquals(31L, action.stopId)
        assertEquals(at, action.eventAt)
        assertEquals(PendingTripAction.State.PENDING, action.state)
    }

    @Test
    fun `a note sends only its trimmed text`() {
        assertEquals("""{"nota":"El pasajero de la parada 3 avisó que no viaja"}""", body(TripCommand.AddNote("  El pasajero de la parada 3 avisó que no viaja \n")))
    }

    @Test
    fun `a quick incident carries type, comment, location and the tap time`() {
        assertEquals(
            """{"viaje_incidencia_tipo_id":1,"comentario":"Tráfico en Av. Miguel Alemán","lat":25.7,"lng":-100.3,"fecha":"2026-11-04T10:06:00-06:00"}""",
            body(TripCommand.ReportIncident(typeId = 1, formal = null, comment = " Tráfico en Av. Miguel Alemán ", location = GeoPoint(25.70, -100.30))),
        )
    }

    @Test
    fun `a formal incident carries cause and effect and omits what is missing`() {
        assertEquals(
            """{"incidente_causa_id":4,"incidente_efecto_id":2,"comentario":"Ponchadura","fecha":"2026-11-04T10:06:00-06:00"}""",
            body(TripCommand.ReportIncident(typeId = null, formal = TripCommand.FormalIncident(4, 2), comment = "Ponchadura", location = null)),
        )
        assertEquals(
            "ambos en el mismo envío y sin comentario vacío",
            """{"viaje_incidencia_tipo_id":1,"incidente_causa_id":4,"incidente_efecto_id":2,"fecha":"2026-11-04T10:06:00-06:00"}""",
            body(TripCommand.ReportIncident(typeId = 1, formal = TripCommand.FormalIncident(4, 2), comment = "   ", location = null)),
        )
    }

    @Test
    fun `notes and incidents map to their own kinds`() {
        fun kind(command: TripCommand) =
            command.toEntity(operatorId = 1, tripId = 252, eventAt = at, createdAt = 0, json = NetworkJson).toDomain()!!.kind

        assertEquals(PendingTripAction.Kind.NOTE, kind(TripCommand.AddNote("Hola")))
        assertEquals(PendingTripAction.Kind.INCIDENT, kind(TripCommand.ReportIncident(1, null, null, null)))
    }
}
