package jsapps.qr.lector.feature.location.domain

import jsapps.qr.lector.core.common.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Test

class TripOdometerTest {

    private val a = GeoPoint(25.7466, -100.3611)
    private val b = GeoPoint(25.7266, -100.3511)

    @Test
    fun `haversine matches the server formula`() {
        assertEquals(2.439, GeoDistance.km(a, b), 0.002)
        assertEquals(0.0, GeoDistance.km(a, a), 0.0)
    }

    @Test
    fun `sums accepted segments`() {
        val odometer = TripOdometer()
            .add(a, 0)
            .add(b, 300_000)
            .add(a, 600_000)
        assertEquals(4.878, odometer.km, 0.004)
    }

    @Test
    fun `segments faster than 200 km per hour are ignored but move the reference`() {
        val odometer = TripOdometer()
            .add(a, 0)
            .add(b, 10_000)
            .add(a, 310_000)
        assertEquals("2.4 km en 10 s = 878 km/h", 2.439, odometer.km, 0.002)
        assertEquals(a, odometer.last)
    }

    @Test
    fun `out of order or repeated times do not add`() {
        val odometer = TripOdometer().add(a, 1_000).add(b, 1_000).add(b, 500)
        assertEquals(0.0, odometer.km, 0.0)
        assertEquals(a, odometer.last)
    }
}
