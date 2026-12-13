package jsapps.qr.lector.feature.trips.presentation

import jsapps.qr.lector.core.common.GeoPoint
import jsapps.qr.lector.feature.trips.domain.TripCommand
import jsapps.qr.lector.feature.trips.presentation.incident.IncidentFormState
import jsapps.qr.lector.feature.trips.presentation.note.NoteFormState
import jsapps.qr.lector.testing.FakeCatalogRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TripFormStateTest {

    @Test
    fun `a note of only spaces cannot be sent and typing stops at 980`() {
        assertFalse(NoteFormState(text = "   ").canSubmit)
        assertTrue(NoteFormState(text = "Voy en camino").canSubmit)
        assertFalse(NoteFormState(text = "Voy en camino", isSubmitting = true).canSubmit)
        assertEquals(980, NoteFormState.clamp("x".repeat(1200)).length)
    }

    private val form = IncidentFormState(catalogs = FakeCatalogRepository.SAMPLE)

    @Test
    fun `a quick incident needs a type from the catalog`() {
        assertFalse(form.canSubmit)
        assertFalse("un id que no está en el catálogo no cuenta", form.copy(typeId = 99).canSubmit)
        assertTrue(form.copy(typeId = 1).canSubmit)
    }

    @Test
    fun `a formal incident needs cause and effect, the type becomes optional`() {
        val formal = form.copy(formal = true)
        assertTrue(formal.typeRequired.not())
        assertFalse(formal.copy(causeId = 4).canSubmit)
        assertTrue(formal.copy(causeId = 4, effectId = 2).canSubmit)
        assertFalse("con tipo pero sin efecto", formal.copy(typeId = 1, causeId = 4).canSubmit)
    }

    @Test
    fun `turning formal off drops cause and effect from what is sent`() {
        val command = form.copy(typeId = 1, formal = false, causeId = 4, effectId = 2, comment = "  ").toCommand(GeoPoint(25.7, -100.3))

        assertEquals(TripCommand.ReportIncident(typeId = 1, formal = null, comment = null, location = GeoPoint(25.7, -100.3)), command)
    }

    @Test
    fun `formal with a type sends both`() {
        val command = form.copy(typeId = 1, formal = true, causeId = 4, effectId = 2, comment = "Ponchadura").toCommand(null)

        assertEquals(TripCommand.ReportIncident(1, TripCommand.FormalIncident(4, 2), "Ponchadura", null), command)
    }

    @Test
    fun `an incomplete form builds nothing and comments stop at 300`() {
        assertNull(form.toCommand(null))
        assertEquals(300, IncidentFormState.clampComment("x".repeat(400)).length)
    }
}
