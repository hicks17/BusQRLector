package jsapps.qr.lector.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class ServerTimeTest {

    @Test
    fun `server local dates are read as America Mexico_City`() {
        val parsed = ServerTime.parseLocal("2026-11-04T09:20:11")!!
        assertEquals("America/Mexico_City", parsed.zone.id)
        assertEquals(Instant.parse("2026-11-04T15:20:11Z"), parsed.toInstant())
    }

    @Test
    fun `utc dates with Z are accepted`() {
        assertEquals(Instant.parse("2026-11-04T15:20:11Z"), ServerTime.parseInstant("2026-11-04T15:20:11Z"))
    }

    @Test
    fun `app dates are iso 8601 with offset`() {
        assertEquals("2026-11-04T07:15:00-06:00", ServerTime.format(Instant.parse("2026-11-04T13:15:00.450Z")))
    }

    @Test
    fun `blank or invalid values are null`() {
        assertNull(ServerTime.parseLocal(null))
        assertNull(ServerTime.parseLocal(""))
        assertNull(ServerTime.parseLocal("ayer"))
    }
}
