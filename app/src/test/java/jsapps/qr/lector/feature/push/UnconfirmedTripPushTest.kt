package jsapps.qr.lector.feature.push

import jsapps.qr.lector.TripLaunch
import jsapps.qr.lector.feature.push.data.UnconfirmedTripPush
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UnconfirmedTripPushTest {

    @Test
    fun `reads viaje_id and the texts the server built`() {
        val push = UnconfirmedTripPush.parse(
            data = mapOf("viaje_id" to "252"),
            title = "Viaje no confirmado",
            body = "El viaje de la ruta Ruta Norte de las 07:15 no ha sido confirmado, da clic para confirmar",
        )

        assertEquals(
            UnconfirmedTripPush(
                tripId = 252,
                title = "Viaje no confirmado",
                body = "El viaje de la ruta Ruta Norte de las 07:15 no ha sido confirmado, da clic para confirmar",
            ),
            push,
        )
    }

    @Test
    fun `other pushes and broken ids are not this alert`() {
        assertNull("ping de Probar conexión", UnconfirmedTripPush.parse(mapOf("tipo" to "ping", "comando_id" to "42"), null, null))
        assertNull(UnconfirmedTripPush.parse(mapOf("viaje_id" to "abc"), "t", "b"))
        assertNull(UnconfirmedTripPush.parse(mapOf("viaje_id" to "0"), "t", "b"))
    }

    @Test
    fun `blank texts fall back to the app ones`() {
        val push = UnconfirmedTripPush.parse(mapOf("viaje_id" to " 7 "), title = " ", body = null)!!

        assertEquals(7L, push.tripId)
        assertNull(push.title)
        assertNull(push.body)
    }

    @Test
    fun `the trip to open comes from our extra or from the push data`() {
        assertEquals(252L, TripLaunch.tripId(ownExtra = 252, pushExtra = null))
        assertEquals("tocar el push con la app en segundo plano", 252L, TripLaunch.tripId(ownExtra = -1, pushExtra = "252"))
        assertNull(TripLaunch.tripId(ownExtra = -1, pushExtra = null))
        assertNull(TripLaunch.tripId(ownExtra = -1, pushExtra = "x"))
    }
}
