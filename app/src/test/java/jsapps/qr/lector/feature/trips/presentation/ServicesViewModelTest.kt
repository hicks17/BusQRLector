package jsapps.qr.lector.feature.trips.presentation

import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.feature.trips.domain.TripDay
import jsapps.qr.lector.feature.trips.domain.TripDomainTest
import jsapps.qr.lector.feature.trips.presentation.list.ServicesScreenState
import jsapps.qr.lector.feature.trips.presentation.list.ServicesViewModel
import jsapps.qr.lector.testing.FakeTripRepository
import jsapps.qr.lector.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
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
        assertEquals(today, repository.refreshedDays.first())
    }

    @Test
    fun `yesterday and tomorrow are preloaded when the screen opens`() = runTest {
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        assertEquals(setOf(today.minusDays(1), today, today.plusDays(1)), repository.refreshedDays.toSet())
        assertEquals(3, repository.refreshedDays.size)
    }

    @Test
    fun `a preloaded quick day shows at once without loading or downloading again`() = runTest {
        val fresh = clock.instant().minusSeconds(30)
        repository.put(TripDay(today.plusDays(1), listOf(TripDomainTest.trip(id = 300, date = today.plusDays(1))), fresh))
        repository.put(TripDay(today.minusDays(1), listOf(TripDomainTest.trip(id = 100, date = today.minusDays(1))), fresh))
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        val downloadsAfterOpen = repository.refreshedDays.size

        vm.onSelectTomorrow()
        assertTrue(vm.uiState.value.isTomorrow)
        assertFalse(vm.uiState.value.isInitialLoading)
        assertEquals(listOf(300L), vm.uiState.value.trips.map { it.id })

        vm.onSelectYesterday()
        assertTrue(vm.uiState.value.isYesterday)
        assertFalse(vm.uiState.value.isInitialLoading)
        assertEquals(listOf(100L), vm.uiState.value.trips.map { it.id })

        assertEquals(downloadsAfterOpen, repository.refreshedDays.size)
    }

    /** Todos los estados por los que pasa la pantalla, no solo el último: un "cargando" de un instante también cuenta. */
    @Test
    fun `switching between cached days never goes through the loading state`() = runTest {
        val old = clock.instant().minusSeconds(3_600)
        listOf(-3L, -1L, 0L, 1L).forEach { repository.put(TripDay(today.plusDays(it), emptyList(), old)) }
        val vm = viewModel()
        val states = mutableListOf<ServicesScreenState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { states += it } }
        repository.refreshGate = CompletableDeferred()
        states.clear()

        vm.onSelectTomorrow()
        vm.onSelectYesterday()
        vm.onSelectToday()
        vm.onSelectDate(today.minusDays(3))
        vm.onSelectTomorrow()

        assertEquals(emptyList<LocalDate>(), states.filter { it.isInitialLoading }.map { it.selectedDate })
        assertTrue(vm.uiState.value.isTomorrow)
    }

    @Test
    fun `switching days while the first download is slow does not cancel or repeat it`() = runTest {
        repository.refreshGate = CompletableDeferred()
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.onSelectTomorrow()
        assertTrue("la primera vez sí hay carga", vm.uiState.value.isInitialLoading)
        vm.onSelectToday()
        vm.onSelectTomorrow()

        assertEquals("una descarga por día", 3, repository.refreshedDays.size)
        assertFalse(vm.uiState.value.showPullIndicator)
    }

    @Test
    fun `returning to a day that failed keeps its error while it retries silently`() = runTest {
        repository.nextRefreshResult = AppResult.Failure(DataError.NoConnection)
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        vm.onSelectTomorrow()
        repository.refreshGate = CompletableDeferred()

        vm.onSelectToday()
        assertFalse(vm.uiState.value.isInitialLoading)
        assertEquals(DataError.NoConnection, vm.uiState.value.blockingError)

        vm.onRefresh()
        assertTrue("Reintentar sí muestra la carga", vm.uiState.value.isInitialLoading)
    }

    @Test
    fun `a quick day without recent cache is downloaded when picked`() = runTest {
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        repository.refreshedDays.clear()

        vm.onSelectYesterday()

        assertEquals(today.minusDays(1), vm.uiState.value.selectedDate)
        assertEquals(listOf(today.minusDays(1)), repository.refreshedDays)
    }

    @Test
    fun `changing the day refreshes silently and only the pull gesture shows the indicator`() = runTest {
        repository.put(TripDay(today, emptyList(), Instant.parse("2026-11-08T05:00:00Z")))
        repository.put(TripDay(today.plusDays(1), emptyList(), Instant.parse("2026-11-08T05:00:00Z")))
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        repository.refreshGate = CompletableDeferred()

        vm.onSelectTomorrow()
        assertTrue(vm.uiState.value.isRefreshing)
        assertFalse(vm.uiState.value.showPullIndicator)

        vm.onRefresh()
        assertTrue(vm.uiState.value.showPullIndicator)

        repository.refreshGate?.complete(Unit)
        assertFalse(vm.uiState.value.showPullIndicator)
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
