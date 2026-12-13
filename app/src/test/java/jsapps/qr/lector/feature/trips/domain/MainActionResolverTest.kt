package jsapps.qr.lector.feature.trips.domain

import jsapps.qr.lector.feature.trips.domain.TripDomainTest.Companion.stop
import jsapps.qr.lector.feature.trips.domain.TripDomainTest.Companion.trip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tabla de APP-OPERADOR-NATIVA.md §4.3, fila por fila. */
class MainActionResolverTest {

    private fun resolve(trip: Trip) = MainActionResolver.resolve(trip)

    @Test
    fun `programado y no desconfirmado - Confirmar`() {
        assertEquals(MainAction.Confirm, resolve(trip(status = TripStatus.SCHEDULED)).main)
    }

    @Test
    fun `desconfirmado - sin boton de accion en cualquier estatus`() {
        TripStatus.entries.forEach { status ->
            val actions = resolve(trip(status = status, stops = listOf(stop(1, registered = false))).copy(unconfirmed = true))
            assertEquals("estatus $status", MainAction.None, actions.main)
            assertFalse(actions.canFinishEarly)
        }
    }

    @Test
    fun `confirmado - Iniciar recorrido`() {
        assertEquals(MainAction.StartRoute, resolve(trip(status = TripStatus.CONFIRMED)).main)
    }

    @Test
    fun `iniciado con paradas pendientes - Llegue a la siguiente sin hora por orden`() {
        val stops = listOf(stop(1, registered = true), stop(2, registered = false), stop(3, registered = false))
        listOf(TripStatus.TO_START, TripStatus.IN_PROGRESS).forEach { status ->
            val actions = resolve(trip(status = status, stops = stops))
            assertEquals(MainAction.ArriveAtStop(stops[1]), actions.main)
            assertTrue("Finalizar secundario con confirmación", actions.canFinishEarly)
        }
    }

    @Test
    fun `iniciado sin paradas pendientes - Finalizar`() {
        val stops = listOf(stop(1, registered = true), stop(2, registered = true))
        listOf(TripStatus.TO_START, TripStatus.IN_PROGRESS).forEach { status ->
            val actions = resolve(trip(status = status, stops = stops))
            assertEquals(MainAction.Finish, actions.main)
            assertFalse(actions.canFinishEarly)
        }
        assertEquals(MainAction.Finish, resolve(trip(status = TripStatus.IN_PROGRESS)).main)
    }

    @Test
    fun `terminado, cancelado u otro - solo lectura`() {
        listOf(TripStatus.FINISHED, TripStatus.CANCELLED, TripStatus.OTHER).forEach { status ->
            val actions = resolve(trip(status = status, stops = listOf(stop(1, registered = false))))
            assertEquals(MainAction.None, actions.main)
            assertFalse(actions.canFinishEarly)
        }
    }
}
