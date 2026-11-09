package jsapps.qr.lector.feature.trips.domain

import jsapps.qr.lector.core.common.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class TripDomainTest {

    private val today = LocalDate.of(2026, 11, 7)

    @Test
    fun `date range goes 7 days back and 7 ahead`() {
        val range = TripDateRange(today)
        assertEquals(LocalDate.of(2026, 10, 31), range.first)
        assertEquals(LocalDate.of(2026, 11, 14), range.last)
        assertEquals(LocalDate.of(2026, 11, 8), range.tomorrow)
        assertTrue(range.first in range)
        assertTrue(range.last in range)
        assertFalse(range.first.minusDays(1) in range)
        assertFalse(range.last.plusDays(1) in range)
        assertEquals(range.last, range.clamp(today.plusDays(30)))
        assertEquals(range.first, range.clamp(today.minusDays(30)))
        assertEquals(today, range.clamp(today))
    }

    @Test
    fun `summary km prefers the reported value, then gps, then planned`() {
        val base = trip(traveledKm = null, plannedKm = 18.5)

        assertEquals(TripSummary.KmSource.REPORTED, TripSummary.of(base.copy(traveledKm = 21.0), gpsEstimateKm = 20.0).kmSource)
        assertEquals(21.0, TripSummary.of(base.copy(traveledKm = 21.0), gpsEstimateKm = 20.0).km!!, 0.0)

        val gps = TripSummary.of(base, gpsEstimateKm = 19.2)
        assertEquals(TripSummary.KmSource.GPS_ESTIMATE, gps.kmSource)
        assertEquals(19.2, gps.km!!, 0.0)

        val planned = TripSummary.of(base)
        assertEquals(TripSummary.KmSource.PLANNED, planned.kmSource)
        assertEquals(18.5, planned.km!!, 0.0)

        val none = TripSummary.of(base.copy(plannedKm = null))
        assertNull(none.km)
        assertNull(none.kmSource)
    }

    @Test
    fun `summary counts registered stops over total`() {
        val summary = TripSummary.of(
            trip(
                stops = listOf(
                    stop(1, registered = true),
                    stop(2, registered = false),
                    stop(3, registered = true),
                ),
            ).copy(reportedPassengers = 34)
        )
        assertEquals(2, summary.registeredStops)
        assertEquals(3, summary.totalStops)
        assertEquals(34, summary.reportedPassengers)
    }

    companion object {
        fun stop(order: Int, registered: Boolean) = TripStop(
            id = order.toLong(),
            order = order,
            name = "Parada $order",
            reference = null,
            location = GeoPoint(25.0, -100.0),
            estimatedTime = null,
            arrivedAt = if (registered) java.time.ZonedDateTime.parse("2026-11-07T07:10:00-06:00[America/Mexico_City]") else null,
        )

        fun trip(
            id: Long = 1,
            date: LocalDate = LocalDate.of(2026, 11, 7),
            status: TripStatus = TripStatus.FINISHED,
            traveledKm: Double? = null,
            plannedKm: Double? = null,
            stops: List<TripStop> = emptyList(),
        ) = Trip(
            id = id,
            date = date,
            status = status,
            statusName = status.name,
            unconfirmed = false,
            routeId = 1,
            routeName = "Ruta",
            clientName = null,
            type = null,
            unitId = null,
            unitName = null,
            plates = null,
            scheduledStart = null,
            scheduledEnd = null,
            confirmedAt = null,
            routeStartedAt = null,
            startedAt = null,
            finishedAt = null,
            reportedPassengers = null,
            traveledKm = traveledKm,
            plannedKm = plannedKm,
            plannedDurationMinutes = null,
            route = emptyList(),
            stops = stops,
            fetchedAt = Instant.parse("2026-11-07T15:00:00Z"),
        )
    }
}
