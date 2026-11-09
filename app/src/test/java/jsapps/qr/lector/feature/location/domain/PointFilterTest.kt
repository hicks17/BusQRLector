package jsapps.qr.lector.feature.location.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class PointFilterTest {

    private fun fix(
        lat: Double = 25.746612,
        lng: Double = -100.361105,
        accuracy: Float? = 8f,
        speed: Float? = 11.8f,
        bearing: Float? = 135f,
    ) = RawFix(lat, lng, accuracy, speed, bearing, timeMillis = Instant.parse("2026-11-04T16:15:00Z").toEpochMilli())

    @Test
    fun `a good fix becomes a point with speed in km per hour`() {
        val point = PointFilter.accept(fix(), maxAccuracyMeters = 50, battery = 81)!!
        assertEquals(42.48, point.speedKmh!!, 0.01)
        assertEquals(135.0, point.bearing!!, 0.0)
        assertEquals(8.0, point.accuracyMeters!!, 0.0)
        assertEquals(81, point.battery)
        assertEquals(Instant.parse("2026-11-04T16:15:00Z"), point.recordedAt)
    }

    @Test
    fun `precision worse than the config limit is dropped`() {
        assertNotNull(PointFilter.accept(fix(accuracy = 50f), maxAccuracyMeters = 50, battery = null))
        assertNull(PointFilter.accept(fix(accuracy = 50.1f), maxAccuracyMeters = 50, battery = null))
        assertNull("el límite viene de config", PointFilter.accept(fix(accuracy = 30f), maxAccuracyMeters = 20, battery = null))
    }

    @Test
    fun `zero zero and out of range coordinates are dropped`() {
        assertNull(PointFilter.accept(fix(lat = 0.0, lng = 0.0), 50, null))
        assertNull(PointFilter.accept(fix(lat = 91.0), 50, null))
        assertNull(PointFilter.accept(fix(lng = -181.0), 50, null))
        assertNull(PointFilter.accept(fix(lat = Double.NaN), 50, null))
    }

    @Test
    fun `optional fields outside the server ranges are sent empty instead of breaking the batch`() {
        val point = PointFilter.accept(fix(speed = 200f, bearing = 361f, accuracy = null), 50, battery = 120)!!
        assertNull("720 km/h no pasa la validación de 0–400", point.speedKmh)
        assertNull(point.bearing)
        assertNull(point.accuracyMeters)
        assertNull(point.battery)
    }

    @Test
    fun `without speed or bearing they stay null`() {
        val point = PointFilter.accept(fix(speed = null, bearing = null), 50, null)!!
        assertNull(point.speedKmh)
        assertNull(point.bearing)
    }
}
