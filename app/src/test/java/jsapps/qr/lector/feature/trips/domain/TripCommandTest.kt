package jsapps.qr.lector.feature.trips.domain

import org.junit.Assert.assertThrows
import org.junit.Test

class TripCommandTest {

    @Test
    fun `a note needs 1 to 980 characters after trimming`() {
        TripCommand.AddNote("a")
        TripCommand.AddNote("x".repeat(980))
        assertThrows(IllegalArgumentException::class.java) { TripCommand.AddNote("   ") }
        assertThrows(IllegalArgumentException::class.java) { TripCommand.AddNote("x".repeat(981)) }
    }

    @Test
    fun `an incident needs a type or a cause and at most 300 characters of comment`() {
        TripCommand.ReportIncident(typeId = 1, formal = null, comment = null, location = null)
        TripCommand.ReportIncident(typeId = null, formal = TripCommand.FormalIncident(4, 2), comment = "x".repeat(300), location = null)
        assertThrows(IllegalArgumentException::class.java) {
            TripCommand.ReportIncident(typeId = null, formal = null, comment = "Algo pasó", location = null)
        }
        assertThrows(IllegalArgumentException::class.java) {
            TripCommand.ReportIncident(typeId = 1, formal = null, comment = "x".repeat(301), location = null)
        }
    }
}
