package jsapps.qr.lector.feature.trips.presentation

import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.feature.trips.domain.SubmitTripActionUseCase
import jsapps.qr.lector.feature.trips.domain.TripCommand
import jsapps.qr.lector.feature.trips.presentation.note.TripNoteViewModel
import jsapps.qr.lector.testing.FakeTripRepository
import jsapps.qr.lector.testing.FakeTripSync
import jsapps.qr.lector.testing.MainDispatcherRule
import jsapps.qr.lector.testing.MutableClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class TripNoteViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeTripRepository()
    private val sync = FakeTripSync()
    private val clock = MutableClock(Instant.parse("2026-11-04T16:20:00Z"))
    private val viewModel = TripNoteViewModel(252, SubmitTripActionUseCase(repository, sync), clock)

    @Test
    fun `sending queues the note with the tap time, asks to sync and closes`() = runTest {
        viewModel.onTextChange("El pasajero de la parada 3 avisó que no viaja")

        viewModel.onSubmit()

        viewModel.sent.first()
        val submitted = repository.submitted.single()
        assertEquals(252L, submitted.tripId)
        assertEquals(TripCommand.AddNote("El pasajero de la parada 3 avisó que no viaja"), submitted.command)
        assertEquals(clock.instant, submitted.eventAt)
        assertEquals(1, sync.requests)
    }

    @Test
    fun `a blank note is not sent`() = runTest {
        viewModel.onTextChange("   ")

        viewModel.onSubmit()

        assertTrue(repository.submitted.isEmpty())
    }

    @Test
    fun `if the queue cannot store it the text stays and an error shows`() = runTest {
        repository.nextSubmitResult = AppResult.Failure(DataError.Storage)
        viewModel.onTextChange("Voy en camino")

        viewModel.onSubmit()

        val state = viewModel.uiState.value
        assertFalse(state.isSubmitting)
        assertNotNull(state.error)
        assertEquals("Voy en camino", state.text)
        assertEquals(0, sync.requests)
    }
}
