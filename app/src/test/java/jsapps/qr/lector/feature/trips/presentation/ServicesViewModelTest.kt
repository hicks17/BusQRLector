package jsapps.qr.lector.feature.trips.presentation

import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.feature.trips.domain.TripDay
import jsapps.qr.lector.feature.trips.domain.TripDomainTest
import jsapps.qr.lector.feature.trips.presentation.list.ServicesViewModel
import jsapps.qr.lector.testing.FakeTripRepository
import jsapps.qr.lector.testing.MainDispatcherRule
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class ServicesViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    // 2026-11-08 05:30 UTC = 2026-11-07 23:30 en Monterrey: "hoy" es el de la empresa, no el UTC.
    private val clock = Clock.fixed(Instant.parse("2026-11-08T05:30:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 11, 7)
    private val repository = FakeTripRepository()

    private fun viewModel() = ServicesViewModel(repository, clock)

    @Test
    fun `opens on today in the company time zone and refreshes it`() = runTest {
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        assertEquals(today, vm.uiState.value.selectedDate)
        assertTrue(vm.uiState.value.isToday)
        assertEquals(listOf(today), repository.refreshedDays)
    }

    @Test
    fun `tomorrow quick pick changes the day and downloads it`() = runTest {
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.onSelectTomorrow()

        assertEquals(today.plusDays(1), vm.uiState.value.selectedDate)
        assertTrue(vm.uiState.value.isTomorrow)
        assertEquals(listOf(today, today.plusDays(1)), repository.refreshedDays)
    }

    @Test
    fun `cached trips stay visible with the stale notice when the refresh fails`() = runTest {
        val fetchedAt = Instant.parse("2026-11-08T04:00:00Z")
        repository.put(TripDay(today, listOf(TripDomainTest.trip(id = 252, date = today)), fetchedAt))
        repository.nextRefreshResult = AppResult.Failure(DataError.NoConnection)

        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        val state = vm.uiState.value
        assertEquals(listOf(252L), state.trips.map { it.id })
        assertEquals(fetchedAt, state.staleSince)
        assertNull(state.blockingError)
    }

    @Test
    fun `without cache a failed refresh is a blocking error that retry clears`() = runTest {
        repository.nextRefreshResult = AppResult.Failure(DataError.NoConnection)
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        assertEquals(DataError.NoConnection, vm.uiState.value.blockingError)

        repository.nextRefreshResult = AppResult.Success(Unit)
        repository.put(TripDay(today, emptyList(), Instant.parse("2026-11-08T05:31:00Z")))
        vm.onRefresh()

        assertNull(vm.uiState.value.blockingError)
        assertTrue(vm.uiState.value.isEmpty)
    }

    @Test
    fun `dates outside the 7 day window are clamped`() = runTest {
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.onSelectDate(today.plusDays(40))

        assertEquals(today.plusDays(7), vm.uiState.value.selectedDate)
    }

    @Test
    fun `picking a date closes the date picker`() = runTest {
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.onOpenDatePicker()
        assertTrue(vm.uiState.value.showDatePicker)
        vm.onSelectDate(today.minusDays(2))

        assertFalse(vm.uiState.value.showDatePicker)
        assertEquals(today.minusDays(2), vm.uiState.value.selectedDate)
    }
}
