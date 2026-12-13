package jsapps.qr.lector.feature.trips.presentation

import jsapps.qr.lector.feature.trips.domain.TripCommand
import jsapps.qr.lector.feature.trips.presentation.detail.FinishFormState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinishFormStateTest {

    @Test
    fun `passengers are required and must be between 0 and 500`() {
        assertFalse(FinishFormState().canSubmit)
        assertTrue(FinishFormState(passengers = "0").canSubmit)
        assertTrue(FinishFormState(passengers = "500").canSubmit)
        assertFalse(FinishFormState(passengers = "501").canSubmit)
        assertTrue(FinishFormState(passengers = "501").showPassengersError)
        assertFalse("vacío todavía no es error", FinishFormState().showPassengersError)
    }

    @Test
    fun `km is optional, accepts comma decimals and must be between 0 and 5000`() {
        assertEquals(TripCommand.Finish(23, null), FinishFormState(passengers = "23").toCommand())
        assertEquals(TripCommand.Finish(23, 18.7), FinishFormState(passengers = "23", km = "18,7").toCommand())
        assertEquals(TripCommand.Finish(23, 5000.0), FinishFormState(passengers = "23", km = "5000").toCommand())
        assertTrue(FinishFormState(passengers = "23", km = "5000.1").showKmError)
        assertNull(FinishFormState(passengers = "23", km = "5000.1").toCommand())
        assertTrue(FinishFormState(passengers = "23", km = ".").showKmError)
    }

    @Test
    fun `inputs are sanitized while typing`() {
        assertEquals("123", FinishFormState.sanitizePassengers("1a2-34"))
        assertEquals("un solo separador decimal", "18.75", FinishFormState.sanitizeKm("18.7.5"))
        assertEquals("18,75", FinishFormState.sanitizeKm("18,7 5km"))
        assertEquals(FinishFormState.MAX_KM_CHARS, FinishFormState.sanitizeKm("123456789").length)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `the domain command refuses out of range passengers`() {
        TripCommand.Finish(passengers = 501, km = null)
    }
}
