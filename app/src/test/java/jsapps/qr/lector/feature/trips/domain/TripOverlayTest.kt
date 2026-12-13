package jsapps.qr.lector.feature.trips.domain

import jsapps.qr.lector.feature.trips.domain.TripDomainTest.Companion.stop
import jsapps.qr.lector.feature.trips.domain.TripDomainTest.Companion.trip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class TripOverlayTest {

    private var nextId = 1L
    private val t0 = Instant.parse("2026-11-07T13:00:00Z")

    private fun action(
        kind: PendingTripAction.Kind,
        tripId: Long = 1,
        stopId: Long? = null,
        passengers: Int? = null,
        km: Double? = null,
        minutes: Long = 0,
        state: PendingTripAction.State = PendingTripAction.State.PENDING,
    ) = PendingTripAction(
        id = nextId++, tripId = tripId, kind = kind, stopId = stopId, passengers = passengers, km = km,
        eventAt = t0.plusSeconds(minutes * 60), state = state, attempts = 0, errorMessage = null, errorCode = null,
    )

    private val stops = listOf(stop(1, registered = false), stop(2, registered = false))

    @Test
    fun `a whole offline trip ends finished with the real event times`() {
        val scheduled = trip(status = TripStatus.SCHEDULED, stops = stops, plannedKm = 18.5)
        val actions = listOf(
            action(PendingTripAction.Kind.CONFIRM, minutes = 0),
            action(PendingTripAction.Kind.START_ROUTE, minutes = 10),
            action(PendingTripAction.Kind.ARRIVE_STOP, stopId = 1, minutes = 20),
            action(PendingTripAction.Kind.ARRIVE_STOP, stopId = 2, minutes = 30),
            action(PendingTripAction.Kind.FINISH, passengers = 23, km = 19.0, minutes = 40),
        )

        val result = TripOverlay.apply(scheduled, actions)

        assertEquals(TripStatus.FINISHED, result.status)
        assertNull(result.statusName)
        assertEquals(t0, result.confirmedAt!!.toInstant())
        assertEquals(t0.plusSeconds(600), result.routeStartedAt!!.toInstant())
        assertEquals("la primera llegada inicia el viaje", t0.plusSeconds(1200), result.startedAt!!.toInstant())
        assertEquals(t0.plusSeconds(1800), result.stops[1].arrivedAt!!.toInstant())
        assertEquals(t0.plusSeconds(2400), result.finishedAt!!.toInstant())
        assertEquals(23, result.reportedPassengers)
        assertEquals(19.0, result.traveledKm!!, 0.0)
        assertEquals(5, result.pendingActions)
        assertEquals("America/Mexico_City", result.confirmedAt!!.zone.id)
    }

    @Test
    fun `first arrival moves en_traslado to en_curso, later arrivals only stamp the stop`() {
        val toStart = trip(status = TripStatus.TO_START, stops = stops)

        val first = TripOverlay.apply(toStart, listOf(action(PendingTripAction.Kind.ARRIVE_STOP, stopId = 1)))
        assertEquals(TripStatus.IN_PROGRESS, first.status)
        assertTrue(first.stops[0].isRegistered)

        val inProgress = trip(status = TripStatus.IN_PROGRESS, stops = stops)
        val later = TripOverlay.apply(inProgress, listOf(action(PendingTripAction.Kind.ARRIVE_STOP, stopId = 2)))
        assertEquals(TripStatus.IN_PROGRESS, later.status)
        assertNull("no hay hora_inicio nueva", later.startedAt)
    }

    @Test
    fun `actions the server would reject are not applied`() {
        val scheduled = trip(status = TripStatus.SCHEDULED, stops = stops)
        val startWithoutConfirm = TripOverlay.apply(scheduled, listOf(action(PendingTripAction.Kind.START_ROUTE)))
        assertEquals(TripStatus.SCHEDULED, startWithoutConfirm.status)

        val arriveBeforeStart = TripOverlay.apply(
            trip(status = TripStatus.CONFIRMED, stops = stops),
            listOf(action(PendingTripAction.Kind.ARRIVE_STOP, stopId = 1)),
        )
        assertTrue(arriveBeforeStart.stops.none { it.isRegistered })

        val finishConfirmed = TripOverlay.apply(trip(status = TripStatus.CONFIRMED), listOf(action(PendingTripAction.Kind.FINISH, passengers = 5)))
        assertEquals(TripStatus.CONFIRMED, finishConfirmed.status)

        val confirmUnconfirmed = TripOverlay.apply(
            trip(status = TripStatus.SCHEDULED).copy(unconfirmed = true),
            listOf(action(PendingTripAction.Kind.CONFIRM)),
        )
        assertEquals(TripStatus.SCHEDULED, confirmUnconfirmed.status)
    }

    @Test
    fun `an already registered stop keeps its original arrival`() {
        val registered = trip(status = TripStatus.IN_PROGRESS, stops = listOf(stop(1, registered = true)))
        val original = registered.stops[0].arrivedAt

        val result = TripOverlay.apply(registered, listOf(action(PendingTripAction.Kind.ARRIVE_STOP, stopId = 1, minutes = 99)))

        assertEquals(original, result.stops[0].arrivedAt)
    }

    @Test
    fun `rejected actions and other trips are not applied but rejections are counted`() {
        val scheduled = trip(id = 1, status = TripStatus.SCHEDULED)
        val result = TripOverlay.apply(
            scheduled,
            listOf(
                action(PendingTripAction.Kind.CONFIRM, state = PendingTripAction.State.REJECTED),
                action(PendingTripAction.Kind.CONFIRM, tripId = 2),
            ),
        )
        assertEquals(TripStatus.SCHEDULED, result.status)
        assertEquals(0, result.pendingActions)
        assertEquals(1, result.rejectedActions)
    }

    @Test
    fun `without actions the server snapshot is returned untouched`() {
        val snapshot = trip(status = TripStatus.CONFIRMED)
        assertSame(snapshot.status, TripOverlay.apply(snapshot, emptyList()).status)
        assertEquals(snapshot, TripOverlay.apply(snapshot, emptyList()))
    }

    @Test
    fun `finish without km keeps the km the server already had`() {
        val result = TripOverlay.apply(
            trip(status = TripStatus.IN_PROGRESS, traveledKm = 12.0),
            listOf(action(PendingTripAction.Kind.FINISH, passengers = 0, km = null)),
        )
        assertEquals(0, result.reportedPassengers)
        assertEquals(12.0, result.traveledKm!!, 0.0)
    }

    @Test
    fun `notes and incidents never change the status but count as pending to send`() {
        val toStart = trip(status = TripStatus.TO_START, stops = stops)

        val result = TripOverlay.apply(
            toStart,
            listOf(action(PendingTripAction.Kind.NOTE), action(PendingTripAction.Kind.INCIDENT)),
        )

        assertEquals(toStart.copy(pendingActions = 2), result)
    }
}
