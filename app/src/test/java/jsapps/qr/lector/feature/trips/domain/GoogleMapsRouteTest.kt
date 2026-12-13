package jsapps.qr.lector.feature.trips.domain

import jsapps.qr.lector.core.common.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleMapsRouteTest {

    private val base = "https://www.google.com/maps/dir/?api=1&travelmode=driving"

    private fun stop(order: Int, registered: Boolean = false) =
        TripDomainTest.stop(order, registered).copy(location = GeoPoint(25.0 + order, -100.5))

    private fun point(order: Int) = "${25.0 + order}%2C-100.5"

    @Test
    fun `without stops there is no route`() {
        assertNull(GoogleMapsRoute.of(emptyList(), RouteOrigin.CurrentLocation))
        assertNull(GoogleMapsRoute.of(listOf(stop(1)), RouteOrigin.FromStop(order = 7)))
    }

    @Test
    fun `from my location it goes through the pending stops in order without an origin`() {
        val route = GoogleMapsRoute.of(listOf(stop(3), stop(1, registered = true), stop(2)), RouteOrigin.CurrentLocation)!!

        assertEquals("$base&destination=${point(3)}&waypoints=${point(2)}", route.url)
        assertEquals(2, route.firstStop)
        assertFalse(route.isPartial)
    }

    @Test
    fun `from my location with every stop registered it shows the whole route`() {
        val route = GoogleMapsRoute.of(listOf(stop(1, true), stop(2, true)), RouteOrigin.CurrentLocation)!!

        assertEquals("$base&destination=${point(2)}&waypoints=${point(1)}", route.url)
    }

    @Test
    fun `from a stop it starts there and follows the next ones`() {
        val route = GoogleMapsRoute.of((1..4).map { stop(it) }, RouteOrigin.FromStop(order = 2))!!

        assertEquals("$base&origin=${point(2)}&destination=${point(4)}&waypoints=${point(3)}", route.url)
        assertEquals(2, route.firstStop)
        assertEquals(4, route.lastStop)
    }

    @Test
    fun `from the last stop it only goes to it`() {
        val route = GoogleMapsRoute.of((1..3).map { stop(it) }, RouteOrigin.FromStop(order = 3))!!

        assertEquals("$base&destination=${point(3)}", route.url)
    }

    @Test
    fun `beyond the Google Maps limit it opens the next stretch`() {
        val stops = (1..20).map { stop(it, registered = it <= 5) }

        val fromHere = GoogleMapsRoute.of(stops, RouteOrigin.CurrentLocation)!!
        assertTrue(fromHere.isPartial)
        assertEquals(6, fromHere.firstStop)
        assertEquals(15, fromHere.lastStop)

        val fromStop = GoogleMapsRoute.of(stops, RouteOrigin.FromStop(order = 12))!!
        assertFalse("de la 12 a la 20 caben", fromStop.isPartial)
        assertEquals(20, fromStop.lastStop)
    }
}
