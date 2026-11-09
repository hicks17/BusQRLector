package jsapps.qr.lector.feature.trips.presentation

import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.feature.trips.domain.TripDomainTest
import jsapps.qr.lector.feature.trips.presentation.list.ServicesScreenState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class ServicesScreenStateTest {

    private val today = LocalDate.of(2026, 11, 7)
    private val fetchedAt = Instant.parse("2026-11-07T16:32:00Z")
    private val base = ServicesScreenState(today = today, selectedDate = today, isDayLoaded = true)

    @Test
    fun `first load without cache shows the spinner`() {
        assertTrue(base.copy(isRefreshing = true).isInitialLoading)
        assertTrue(base.copy(isDayLoaded = false).isInitialLoading)
        assertFalse(base.copy(fetchedAt = fetchedAt, isRefreshing = true).isInitialLoading)
    }

    @Test
    fun `no cache and failed refresh is a blocking error`() {
        val state = base.copy(refreshError = DataError.NoConnection)
        assertEquals(DataError.NoConnection, state.blockingError)
        assertNull(state.staleSince)
    }

    @Test
    fun `cache and failed refresh shows the stale banner instead`() {
        val state = base.copy(fetchedAt = fetchedAt, trips = listOf(TripDomainTest.trip()), refreshError = DataError.NoConnection)
        assertNull(state.blockingError)
        assertEquals(fetchedAt, state.staleSince)
        assertFalse(state.isEmpty)
    }

    @Test
    fun `an empty day that was downloaded is the empty state, not an error`() {
        val state = base.copy(fetchedAt = fetchedAt)
        assertTrue(state.isEmpty)
        assertNull(state.blockingError)
        assertNull(state.staleSince)
    }

    @Test
    fun `quick picks follow today and tomorrow`() {
        assertTrue(base.isToday)
        assertTrue(base.copy(selectedDate = today.plusDays(1)).isTomorrow)
        assertFalse(base.copy(selectedDate = today.plusDays(2)).isTomorrow)
    }
}
