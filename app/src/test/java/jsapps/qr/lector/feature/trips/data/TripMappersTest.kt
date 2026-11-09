package jsapps.qr.lector.feature.trips.data

import jsapps.qr.lector.core.common.GeoPoint
import jsapps.qr.lector.core.database.entity.TripWithStops
import jsapps.qr.lector.core.network.NetworkJson
import jsapps.qr.lector.feature.trips.data.mapper.toDomain
import jsapps.qr.lector.feature.trips.data.mapper.toEntity
import jsapps.qr.lector.feature.trips.data.mapper.toStopEntities
import jsapps.qr.lector.feature.trips.data.remote.dto.TripDto
import jsapps.qr.lector.feature.trips.domain.Trip
import jsapps.qr.lector.feature.trips.domain.TripStatus
import jsapps.qr.lector.testing.TripFixtures
import kotlinx.serialization.builtins.ListSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class TripMappersTest {

    private val fetchedAt = Instant.parse("2026-11-04T16:30:00Z").toEpochMilli()

    private fun parse(json: String): List<TripDto> = NetworkJson.decodeFromString(ListSerializer(TripDto.serializer()), json)

    /** DTO → filas de Room → dominio: el mismo camino que sigue la app. */
    private fun TripDto.roundTrip(): Trip =
        TripWithStops(toEntity(fetchedAt, NetworkJson), toStopEntities()).toDomain(NetworkJson)!!

    @Test
    fun `literal trip from the contract maps every field`() {
        val trip = parse(TripFixtures.VIAJES_OK).single().roundTrip()

        assertEquals(252L, trip.id)
        assertEquals(LocalDate.of(2026, 11, 4), trip.date)
        assertEquals(TripStatus.SCHEDULED, trip.status)
        assertEquals("Programado", trip.statusName)
        assertFalse(trip.unconfirmed)
        assertEquals("Apodaca - Planta Norte", trip.routeName)
        assertEquals("Industrias Demo", trip.clientName)
        assertEquals("Entrada", trip.type)
        assertEquals("MTY-101", trip.unitName)
        assertEquals("ABC-123", trip.plates)
        assertEquals(Instant.parse("2026-11-04T16:00:00Z"), trip.scheduledStart!!.toInstant())
        assertEquals("America/Mexico_City", trip.scheduledStart!!.zone.id)
        assertNull(trip.confirmedAt)
        assertEquals(18.5, trip.plannedKm!!, 0.0)
        assertNull(trip.traveledKm)
        assertEquals(55, trip.plannedDurationMinutes)
        assertEquals(listOf(GeoPoint(25.7466, -100.3611), GeoPoint(25.7266, -100.3511)), trip.route)
        assertEquals(Instant.ofEpochMilli(fetchedAt), trip.fetchedAt)

        val stop = trip.stops.single()
        assertEquals(31L, stop.id)
        assertEquals(1, stop.order)
        assertEquals("Plaza Apodaca", stop.name)
        assertEquals("Frente al OXXO", stop.reference)
        assertEquals(LocalTime.of(10, 5), stop.estimatedTime)
        assertFalse(stop.isRegistered)
    }

    @Test
    fun `stops are ordered by orden and hora_llegada marks them as registered`() {
        val trip = parse(TripFixtures.list(TripFixtures.trip(id = 7, date = "2026-11-03"))).single().roundTrip()

        assertEquals(listOf(1, 2), trip.stops.map { it.order })
        assertTrue(trip.stops[0].isRegistered)
        assertFalse(trip.stops[1].isRegistered)
        assertEquals(1, trip.registeredStops)
        assertEquals(12L, trip.nextPendingStop?.id)
        assertEquals(TripStatus.IN_PROGRESS, trip.status)
        assertTrue(trip.status.isActive)
    }

    @Test
    fun `nullable fields from the server do not break the mapping`() {
        val trip = parse(TripFixtures.list(TripFixtures.trip(id = 8, date = "2026-11-04", arrivedAt = null, unconfirmed = null)))
            .single().roundTrip()

        assertTrue(trip.route.isEmpty())
        assertNull(trip.unitName)
        assertNull(trip.plates)
        assertFalse(trip.unconfirmed)
        assertNull(trip.stops.first { it.order == 2 }.name)
    }

    @Test
    fun `unknown status from the web is read only and keeps its server name`() {
        val json = """[{"id":9,"fecha":"2026-11-04","estatus":"en_revision","estatus_nombre":"En revisión"}]"""
        val trip = parse(json).single().roundTrip()

        assertEquals(TripStatus.OTHER, trip.status)
        assertFalse(trip.status.isActive)
        assertEquals("En revisión", trip.statusName)
        assertTrue(trip.stops.isEmpty())
    }

    @Test
    fun `missing estatus_nombre falls back to the status key`() {
        val trip = parse("""[{"id":10,"fecha":"2026-11-04","estatus":"cancelado"}]""").single().roundTrip()
        assertEquals(TripStatus.CANCELLED, trip.status)
        assertEquals("cancelado", trip.statusName)
    }

    @Test
    fun `every documented status maps from its clave`() {
        mapOf(
            "programado" to TripStatus.SCHEDULED,
            "confirmado" to TripStatus.CONFIRMED,
            "en_traslado" to TripStatus.TO_START,
            "en_curso" to TripStatus.IN_PROGRESS,
            "terminado" to TripStatus.FINISHED,
            "cancelado" to TripStatus.CANCELLED,
        ).forEach { (key, status) -> assertEquals(status, TripStatus.fromWire(key)) }
        assertEquals(TripStatus.OTHER, TripStatus.fromWire(null))
    }
}
