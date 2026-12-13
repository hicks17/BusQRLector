package jsapps.qr.lector.feature.trips.presentation

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.R
import jsapps.qr.lector.core.ui.UiText
import jsapps.qr.lector.feature.trips.domain.PendingTripAction
import jsapps.qr.lector.feature.trips.domain.TripCommand
import jsapps.qr.lector.core.helpers.LocationHelper
import jsapps.qr.lector.domain.repository.PassengersRepository
import jsapps.qr.lector.domain.usecases.AddPassengerWithoutQrUseCase
import jsapps.qr.lector.domain.usecases.RemovePassengerUseCase
import jsapps.qr.lector.feature.trips.domain.TripDay
import jsapps.qr.lector.feature.trips.domain.TripDomainTest
import jsapps.qr.lector.feature.trips.domain.TripStatus
import jsapps.qr.lector.feature.trips.presentation.detail.ServiceDetailVM
import jsapps.qr.lector.feature.trips.domain.SubmitTripActionUseCase
import jsapps.qr.lector.core.device.DeviceStatusReader
import jsapps.qr.lector.feature.location.data.TrackingStatusStore
import jsapps.qr.lector.core.featureflags.domain.FeatureFlag
import jsapps.qr.lector.testing.FakeFeatureFlags
import jsapps.qr.lector.testing.FakeLocationRepository
import jsapps.qr.lector.testing.FakeTripRepository
import jsapps.qr.lector.testing.FakeTripSync
import jsapps.qr.lector.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ServiceDetailVMTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val clock = Clock.fixed(Instant.parse("2026-11-07T16:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 11, 7)
    private val repository = FakeTripRepository()

    private object NoPassengers : PassengersRepository {
        override fun addPassengerWithQr(serviceId: Int, passengerId: Int, lat: Double, lng: Double): Flow<Resource<Int>> = emptyFlow()
        override fun addPassengerWithoutQr(serviceId: Int, lat: Double, lng: Double): Flow<Resource<Int>> = emptyFlow()
        override fun removePassenger(serviceId: Int): Flow<Resource<Int>> = emptyFlow()
    }

    private val sync = FakeTripSync()
    private val locationRepository = FakeLocationRepository()
    private val trackingStatus = TrackingStatusStore()
    private val featureFlags = FakeFeatureFlags()

    private fun viewModel(tripId: Long) = ServiceDetailVM(
        tripId = tripId,
        tripRepository = repository,
        submitTripAction = SubmitTripActionUseCase(repository, sync),
        addPassengerWithoutQrUseCase = AddPassengerWithoutQrUseCase(NoPassengers),
        removePassengerUseCase = RemovePassengerUseCase(NoPassengers),
        locationHelper = LocationHelper(ApplicationProvider.getApplicationContext()),
        deviceStatusReader = DeviceStatusReader(ApplicationProvider.getApplicationContext()),
        locationRepository = locationRepository,
        trackingStatusStore = trackingStatus,
        featureFlags = featureFlags,
        clock = clock,
    )

    private fun cache(vararg statuses: Pair<Long, TripStatus>) {
        repository.put(
            TripDay(
                date = today,
                trips = statuses.map { (id, status) -> TripDomainTest.trip(id = id, date = today, status = status, plannedKm = 18.5) },
                fetchedAt = Instant.parse("2026-11-07T15:00:00Z"),
            )
        )
    }

    @Test
    fun `shows the cached trip and refreshes it from the server`() = runTest {
        cache(252L to TripStatus.SCHEDULED)

        val vm = viewModel(252)

        assertEquals(252L, vm.uiState.value.trip?.id)
        assertEquals(listOf(252L), repository.refreshedTrips)
        assertFalse(vm.uiState.value.isRefreshing)
        assertNull(vm.uiState.value.summary)
    }

    @Test
    fun `opening refreshes silently and only a user refresh shows the pull indicator`() = runTest {
        cache(252L to TripStatus.SCHEDULED)
        repository.refreshGate = CompletableDeferred()

        val vm = viewModel(252)
        assertTrue(vm.uiState.value.isRefreshing)
        assertFalse(vm.uiState.value.showPullIndicator)

        vm.refresh()
        assertTrue(vm.uiState.value.showPullIndicator)

        repository.refreshGate?.complete(Unit)
        assertFalse(vm.uiState.value.showPullIndicator)
    }

    @Test
    fun `a failed refresh keeps the trip and exposes the error for the banner`() = runTest {
        cache(252L to TripStatus.IN_PROGRESS)
        repository.nextRefreshResult = AppResult.Failure(DataError.Timeout)

        val vm = viewModel(252)

        assertNotNull(vm.uiState.value.trip)
        assertEquals(DataError.Timeout, vm.uiState.value.refreshError)
        assertTrue(vm.uiState.value.showPassengers)
    }

    @Test
    fun `boarding is offered only once the trip is in progress`() = runTest {
        cache(1L to TripStatus.CONFIRMED, 2L to TripStatus.TO_START, 3L to TripStatus.IN_PROGRESS, 4L to TripStatus.FINISHED)

        assertEquals(listOf(false, false, true, false), (1L..4L).map { viewModel(it).uiState.value.showPassengers })
    }

    @Test
    fun `the remote flag hides and shows the passengers section while the trip is open`() = runTest {
        cache(252L to TripStatus.IN_PROGRESS)
        val vm = viewModel(252)
        assertTrue(vm.uiState.value.showPassengers)

        featureFlags.set(FeatureFlag.PASSENGER_QR, false)
        assertFalse(vm.uiState.value.showPassengers)

        featureFlags.set(FeatureFlag.PASSENGER_QR, true)
        assertTrue(vm.uiState.value.showPassengers)
    }

    @Test
    fun `a finished trip shows the summary with planned km as fallback`() = runTest {
        cache(252L to TripStatus.FINISHED)

        val summary = viewModel(252).uiState.value.summary!!

        assertEquals(18.5, summary.km!!, 0.0)
    }

    @Test
    fun `a trip that disappeared from the server is reported as not found`() = runTest {
        cache(252L to TripStatus.SCHEDULED)

        val vm = viewModel(999)

        assertTrue(vm.uiState.value.notFound)
    }

    private fun cacheTrip(trip: jsapps.qr.lector.feature.trips.domain.Trip) {
        repository.put(TripDay(date = today, trips = listOf(trip), fetchedAt = Instant.parse("2026-11-07T15:00:00Z")))
    }

    @Test
    fun `the main button queues the command for the trip state with the tap time`() = runTest {
        cacheTrip(TripDomainTest.trip(id = 252, date = today, status = TripStatus.SCHEDULED))
        val vm = viewModel(252)

        vm.onMainAction()

        val submitted = repository.submitted.single()
        assertEquals(TripCommand.Confirm, submitted.command)
        assertEquals(clock.instant(), submitted.eventAt)
        assertEquals("se pide el envío", 1, sync.requests)
        assertTrue("pausa contra doble toque", vm.uiState.value.isSubmitting)
        vm.onMainAction()
        assertEquals("el segundo toque no inicia el recorrido", 1, repository.submitted.size)

        advanceUntilIdle()
        assertFalse(vm.uiState.value.isSubmitting)
    }

    @Test
    fun `each trip action tells what comes next until the operator closes it`() = runTest {
        val stops = listOf(TripDomainTest.stop(1, registered = false), TripDomainTest.stop(2, registered = false))
        cacheTrip(TripDomainTest.trip(id = 7, date = today, status = TripStatus.SCHEDULED, stops = stops))
        val vm = viewModel(7)

        vm.onMainAction()
        assertEquals(UiText.Resource(R.string.next_step_confirmed), vm.uiState.value.nextStep)
        vm.onNextStepShown()
        assertNull(vm.uiState.value.nextStep)
        advanceUntilIdle()

        cacheTrip(TripDomainTest.trip(id = 7, date = today, status = TripStatus.CONFIRMED, stops = stops))
        vm.onMainAction()
        assertEquals(UiText.Resource(R.string.next_step_route_started, listOf(1)), vm.uiState.value.nextStep)
        advanceUntilIdle()

        cacheTrip(TripDomainTest.trip(id = 7, date = today, status = TripStatus.IN_PROGRESS, stops = stops))
        vm.onMainAction()
        assertEquals(UiText.Resource(R.string.next_step_arrived, listOf(1, 2)), vm.uiState.value.nextStep)
        advanceUntilIdle()

        val lastPending = listOf(TripDomainTest.stop(1, registered = true), TripDomainTest.stop(2, registered = false))
        cacheTrip(TripDomainTest.trip(id = 7, date = today, status = TripStatus.IN_PROGRESS, stops = lastPending))
        vm.onMainAction()
        assertEquals(UiText.Resource(R.string.next_step_last_stop, listOf(2)), vm.uiState.value.nextStep)
    }

    @Test
    fun `a failed action does not announce a next step`() = runTest {
        cacheTrip(TripDomainTest.trip(id = 252, date = today, status = TripStatus.SCHEDULED))
        repository.nextSubmitResult = AppResult.Failure(DataError.Storage)
        val vm = viewModel(252)

        vm.onMainAction()

        assertNull(vm.uiState.value.nextStep)
    }

    @Test
    fun `start route and arrivals go without coordinates when there is no location permission`() = runTest {
        cacheTrip(TripDomainTest.trip(id = 7, date = today, status = TripStatus.CONFIRMED))
        viewModel(7).onMainAction()
        assertEquals(TripCommand.StartRoute(location = null), repository.submitted.last().command)
        advanceUntilIdle()

        val stops = listOf(TripDomainTest.stop(1, registered = true), TripDomainTest.stop(2, registered = false))
        cacheTrip(TripDomainTest.trip(id = 7, date = today, status = TripStatus.IN_PROGRESS, stops = stops))
        viewModel(7).onMainAction()
        assertEquals(TripCommand.ArriveAtStop(stopId = 2, location = null), repository.submitted.last().command)
    }

    @Test
    fun `finish opens the form and only submits valid passengers and km`() = runTest {
        cacheTrip(TripDomainTest.trip(id = 7, date = today, status = TripStatus.IN_PROGRESS))
        val vm = viewModel(7)

        vm.onMainAction()
        assertEquals(0, vm.uiState.value.finishForm?.pendingStops)
        vm.onSubmitFinish()
        assertTrue("sin pasajeros no se envía", repository.submitted.isEmpty())

        vm.onFinishPassengersChange("501")
        vm.onSubmitFinish()
        assertTrue(repository.submitted.isEmpty())

        vm.onFinishPassengersChange("23")
        vm.onFinishKmChange("18,7")
        vm.onSubmitFinish()

        assertEquals(TripCommand.Finish(passengers = 23, km = 18.7), repository.submitted.single().command)
        assertNull(vm.uiState.value.finishForm)
    }

    @Test
    fun `early finish asks first and then opens the form with the pending stops`() = runTest {
        val stops = listOf(TripDomainTest.stop(1, registered = true), TripDomainTest.stop(2, registered = false), TripDomainTest.stop(3, registered = false))
        cacheTrip(TripDomainTest.trip(id = 7, date = today, status = TripStatus.IN_PROGRESS, stops = stops))
        val vm = viewModel(7)

        vm.onEarlyFinish()
        assertTrue(vm.uiState.value.showEarlyFinishWarning)
        assertNull(vm.uiState.value.finishForm)

        vm.onConfirmEarlyFinish()

        assertFalse(vm.uiState.value.showEarlyFinishWarning)
        assertEquals(2, vm.uiState.value.finishForm?.pendingStops)
    }

    @Test
    fun `an unconfirmed trip has no action to run`() = runTest {
        cacheTrip(TripDomainTest.trip(id = 252, date = today, status = TripStatus.SCHEDULED).copy(unconfirmed = true))
        val vm = viewModel(252)

        vm.onMainAction()

        assertTrue(repository.submitted.isEmpty())
        assertEquals(jsapps.qr.lector.feature.trips.domain.MainAction.None, vm.uiState.value.tripActions?.main)
    }

    @Test
    fun `rejected actions are shown and can be dismissed`() = runTest {
        cacheTrip(TripDomainTest.trip(id = 252, date = today, status = TripStatus.SCHEDULED))
        repository.rejected.value = listOf(
            PendingTripAction(
                id = 5, tripId = 252, kind = PendingTripAction.Kind.CONFIRM, stopId = null, passengers = null, km = null,
                eventAt = clock.instant(), state = PendingTripAction.State.REJECTED, attempts = 1,
                errorMessage = "Monitoreo desconfirmó este viaje", errorCode = "VIAJE_DESCONFIRMADO",
            )
        )
        val vm = viewModel(252)
        assertEquals(1, vm.uiState.value.rejectedActions.size)

        vm.onDismissRejection(5)

        assertEquals(listOf(5L), repository.dismissed)
        assertTrue(vm.uiState.value.rejectedActions.isEmpty())
    }

    @Test
    fun `a storage failure while queuing is shown to the operator`() = runTest {
        cacheTrip(TripDomainTest.trip(id = 252, date = today, status = TripStatus.SCHEDULED))
        repository.nextSubmitResult = AppResult.Failure(DataError.Storage)
        val vm = viewModel(252)

        vm.onMainAction()

        assertEquals(UiText.Resource(R.string.error_storage), vm.uiState.value.actionError)
        assertEquals("no se pide envío de algo que no se guardó", 0, sync.requests)
    }
}
