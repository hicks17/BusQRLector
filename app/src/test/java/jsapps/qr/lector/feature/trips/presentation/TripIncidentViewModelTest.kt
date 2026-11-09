package jsapps.qr.lector.feature.trips.presentation

import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.core.common.GeoPoint
import jsapps.qr.lector.feature.catalogs.domain.Catalogs
import jsapps.qr.lector.feature.trips.domain.SubmitTripActionUseCase
import jsapps.qr.lector.feature.trips.domain.TripCommand
import jsapps.qr.lector.feature.trips.presentation.incident.TripIncidentViewModel
import jsapps.qr.lector.testing.FakeCatalogRepository
import jsapps.qr.lector.testing.FakeTripRepository
import jsapps.qr.lector.testing.FakeTripSync
import jsapps.qr.lector.testing.MainDispatcherRule
import jsapps.qr.lector.testing.MutableClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class TripIncidentViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeTripRepository()
    private val sync = FakeTripSync()
    private val catalogs = FakeCatalogRepository()
    private val clock = MutableClock(Instant.parse("2026-11-04T16:20:00Z"))
    private var location: GeoPoint? = null

    private fun viewModel() = TripIncidentViewModel(
        tripId = 252,
        catalogRepository = catalogs,
        submitTripAction = SubmitTripActionUseCase(repository, sync),
        eventLocation = { location },
        clock = clock,
    )

    @Test
    fun `opening the screen reloads the catalogs and shows the cached ones`() = runTest {
        val viewModel = viewModel()

        assertEquals(1, catalogs.refreshes)
        assertEquals(FakeCatalogRepository.SAMPLE, viewModel.uiState.value.catalogs)
        assertNull(viewModel.uiState.value.catalogsError)
    }

    @Test
    fun `offline with cached catalogs the form still works`() = runTest {
        catalogs.nextRefreshResult = AppResult.Failure(DataError.NoConnection)
        val viewModel = viewModel()

        viewModel.onTypeSelected(1)

        assertNotNull(viewModel.uiState.value.catalogsError)
        assertTrue(viewModel.uiState.value.canSubmit)
    }

    @Test
    fun `a formal incident is queued with the tap time and closes the screen`() = runTest {
        val viewModel = viewModel()
        viewModel.onFormalChange(true)
        viewModel.onCauseSelected(4)
        viewModel.onEffectSelected(2)
        viewModel.onCommentChange("Ponchadura")

        viewModel.onSubmit()

        viewModel.sent.first()
        val submitted = repository.submitted.single()
        assertEquals(
            TripCommand.ReportIncident(typeId = null, formal = TripCommand.FormalIncident(4, 2), comment = "Ponchadura", location = null),
            submitted.command,
        )
        assertEquals(clock.instant, submitted.eventAt)
        assertEquals(1, sync.requests)
    }

    @Test
    fun `a quick incident carries the location read when tapping send`() = runTest {
        location = GeoPoint(25.70, -100.30)
        val viewModel = viewModel()
        viewModel.onTypeSelected(1)

        viewModel.onSubmit()

        viewModel.sent.first()
        assertEquals(
            TripCommand.ReportIncident(typeId = 1, formal = null, comment = null, location = GeoPoint(25.70, -100.30)),
            repository.submitted.single().command,
        )
    }

    @Test
    fun `without a type or a complete formal incident nothing is sent`() = runTest {
        val viewModel = viewModel()
        viewModel.onFormalChange(true)
        viewModel.onCauseSelected(4)

        viewModel.onSubmit()

        assertTrue(repository.submitted.isEmpty())
    }

    @Test
    fun `with no catalogs at all the screen offers to retry`() = runTest {
        catalogs.catalogs.value = Catalogs()
        catalogs.nextRefreshResult = AppResult.Failure(DataError.NoConnection)
        val viewModel = viewModel()

        assertTrue(viewModel.uiState.value.catalogs.isEmpty)
        catalogs.nextRefreshResult = AppResult.Success(Unit)
        viewModel.onRetryCatalogs()

        assertEquals(2, catalogs.refreshes)
        assertNull(viewModel.uiState.value.catalogsError)
    }
}
