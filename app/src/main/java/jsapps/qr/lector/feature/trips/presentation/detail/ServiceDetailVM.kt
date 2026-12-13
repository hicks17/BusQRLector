package jsapps.qr.lector.feature.trips.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import jsapps.qr.lector.R
import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.ServerTime
import jsapps.qr.lector.core.device.DeviceStatusReader
import jsapps.qr.lector.core.featureflags.domain.FeatureFlag
import jsapps.qr.lector.core.featureflags.domain.FeatureFlags
import jsapps.qr.lector.core.helpers.LocationHelper
import jsapps.qr.lector.core.ui.UiText
import jsapps.qr.lector.core.ui.toUiText
import jsapps.qr.lector.domain.usecases.AddPassengerWithoutQrUseCase
import jsapps.qr.lector.domain.usecases.RemovePassengerUseCase
import jsapps.qr.lector.feature.location.data.TrackingStatusStore
import jsapps.qr.lector.feature.location.domain.LocationRepository
import jsapps.qr.lector.feature.trips.domain.MainAction
import jsapps.qr.lector.feature.trips.domain.MainActionResolver
import jsapps.qr.lector.feature.trips.domain.SubmitTripActionUseCase
import jsapps.qr.lector.feature.trips.domain.Trip
import jsapps.qr.lector.feature.trips.domain.TripCommand
import jsapps.qr.lector.feature.trips.domain.TripRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant

@HiltViewModel(assistedFactory = ServiceDetailVM.Factory::class)
class ServiceDetailVM @AssistedInject constructor(
    @Assisted val tripId: Long,
    private val tripRepository: TripRepository,
    private val submitTripAction: SubmitTripActionUseCase,
    private val addPassengerWithoutQrUseCase: AddPassengerWithoutQrUseCase,
    private val removePassengerUseCase: RemovePassengerUseCase,
    private val locationHelper: LocationHelper,
    private val deviceStatusReader: DeviceStatusReader,
    locationRepository: LocationRepository,
    trackingStatusStore: TrackingStatusStore,
    featureFlags: FeatureFlags,
    private val clock: Clock,
) : ViewModel(), ServiceDetailActions {

    @AssistedFactory
    interface Factory {
        fun create(tripId: Long): ServiceDetailVM
    }

    private val _uiState = MutableStateFlow(ServiceDetailScreenState(today = ServerTime.today(clock)))
    val uiState = _uiState.asStateFlow()

    private val _events = Channel<ServicesUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var refreshJob: Job? = null

    init {
        tripRepository.observeTrip(tripId)
            .onEach { trip -> _uiState.update { it.copy(trip = trip, isLoaded = true) } }
            .launchIn(viewModelScope)
        tripRepository.observeRejectedActions(tripId)
            .onEach { rejected -> _uiState.update { it.copy(rejectedActions = rejected) } }
            .launchIn(viewModelScope)
        locationRepository.observeTripGpsKm(tripId)
            .onEach { km -> _uiState.update { it.copy(gpsKm = km) } }
            .launchIn(viewModelScope)
        featureFlags.observe(FeatureFlag.PASSENGER_QR)
            .onEach { enabled -> _uiState.update { it.copy(passengerQrEnabled = enabled) } }
            .launchIn(viewModelScope)
        trackingStatusStore.status
            .map { it.lastFix }
            .filterNotNull()
            .onEach { fix -> _uiState.update { it.copy(currentPosition = fix) } }
            .launchIn(viewModelScope)
        viewModelScope.launch {
            // Sin viaje iniciado el servicio no corre: una lectura para ubicar al operador en el mapa.
            if (_uiState.value.currentPosition == null) {
                locationHelper.getEventLocation()?.let { position ->
                    _uiState.update { if (it.currentPosition == null) it.copy(currentPosition = position) else it }
                }
            }
        }
        // Al abrir se actualiza en silencio sobre la caché: el indicador de pull es solo para el gesto o el botón.
        refresh(userInitiated = false)
    }

    override fun refresh() = refresh(userInitiated = true)

    private fun refresh(userInitiated: Boolean) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, isUserRefresh = userInitiated, refreshError = null) }
            val result = tripRepository.refreshTrip(tripId)
            _uiState.update {
                it.copy(isRefreshing = false, isUserRefresh = false, refreshError = (result as? AppResult.Failure)?.error)
            }
        }
    }

    override fun onMainAction() {
        val state = _uiState.value
        val trip = state.trip ?: return
        if (state.isSubmitting) return
        when (val main = MainActionResolver.resolve(trip).main) {
            MainAction.Confirm -> submit { TripCommand.Confirm }
            MainAction.StartRoute -> {
                submit { TripCommand.StartRoute(locationHelper.getEventLocation()) }
                // El recorrido no se bloquea, pero sin ubicación precisa monitoreo no verá la unidad.
                if (!deviceStatusReader.refresh().fineLocation) _uiState.update { it.copy(openPermissionsRequested = true) }
            }
            is MainAction.ArriveAtStop -> submit { TripCommand.ArriveAtStop(main.stop.id, locationHelper.getEventLocation()) }
            MainAction.Finish -> openFinishForm(trip)
            MainAction.None -> Unit
        }
    }

    override fun onEarlyFinish() {
        if (_uiState.value.tripActions?.canFinishEarly == true) _uiState.update { it.copy(showEarlyFinishWarning = true) }
    }

    override fun onConfirmEarlyFinish() {
        _uiState.update { it.copy(showEarlyFinishWarning = false) }
        _uiState.value.trip?.let(::openFinishForm)
    }

    override fun onDismissEarlyFinish() {
        _uiState.update { it.copy(showEarlyFinishWarning = false) }
    }

    override fun onFinishPassengersChange(value: String) {
        _uiState.update { state ->
            state.copy(finishForm = state.finishForm?.copy(passengers = FinishFormState.sanitizePassengers(value)))
        }
    }

    override fun onFinishKmChange(value: String) {
        _uiState.update { state -> state.copy(finishForm = state.finishForm?.copy(km = FinishFormState.sanitizeKm(value))) }
    }

    override fun onSubmitFinish() {
        val command = _uiState.value.finishForm?.toCommand() ?: return
        _uiState.update { it.copy(finishForm = null) }
        submit { command }
    }

    override fun onDismissFinish() {
        _uiState.update { it.copy(finishForm = null) }
    }

    override fun onDismissRejection(actionId: Long) {
        viewModelScope.launch { tripRepository.dismissRejectedAction(actionId) }
    }

    override fun onDismissActionError() {
        _uiState.update { it.copy(actionError = null) }
    }

    override fun onNextStepShown() {
        _uiState.update { it.copy(nextStep = null) }
    }

    override fun onPermissionsRequestHandled() {
        _uiState.update { it.copy(openPermissionsRequested = false) }
    }

    override fun onUseGpsKm() {
        _uiState.update { state ->
            val suggestion = state.finishForm?.gpsKmSuggestion ?: return@update state
            state.copy(finishForm = state.finishForm.copy(km = suggestion))
        }
    }

    private fun openFinishForm(trip: Trip) {
        _uiState.update {
            it.copy(finishForm = FinishFormState(pendingStops = trip.stops.size - trip.registeredStops, gpsKm = it.gpsKm))
        }
    }

    private fun submit(build: suspend () -> TripCommand) {
        // La hora del evento es la del toque, aunque leer el GPS tarde unos segundos.
        val tappedAt: Instant = clock.instant()
        val before = _uiState.value.trip
        _uiState.update { it.copy(isSubmitting = true, actionError = null) }
        viewModelScope.launch {
            val command = build()
            val result = submitTripAction(tripId, command, tappedAt)
            _uiState.update { state ->
                when (result) {
                    is AppResult.Failure -> state.copy(actionError = result.error.toUiText())
                    // Encolada cuenta como hecha (sin red se envía después): se avisa el siguiente paso.
                    is AppResult.Success -> state.copy(nextStep = before?.let { NextStepGuide.after(command, it) })
                }
            }
            // El botón cambia al instante a la siguiente acción: sin esta pausa, un doble toque en "Confirmar"
            // iniciaría el recorrido.
            delay(ACTION_COOLDOWN_MS)
            _uiState.update { it.copy(isSubmitting = false) }
        }
    }

    private companion object {
        const val ACTION_COOLDOWN_MS = 800L
    }

    // ---------- Pasajeros a bordo (función heredada) ----------

    private val legacyServiceId: Int get() = tripId.toInt()

    override fun updatePassengersCount(count: Int) {
        _uiState.update { it.copy(boardedPassengers = count) }
    }

    override fun addPassengerWithoutQr() {
        viewModelScope.launch {
            _uiState.update { it.copy(actionLoadingMessage = UiText.Resource(R.string.passengers_registering)) }
            val location = locationHelper.getCurrentLocation()

            addPassengerWithoutQrUseCase(
                serviceId = legacyServiceId,
                lat = location?.latitude ?: 0.0,
                lng = location?.longitude ?: 0.0
            ).collect { resource ->
                when (resource) {
                    is Resource.Loading -> Unit
                    is Resource.Success -> {
                        _uiState.update { it.copy(boardedPassengers = resource.data, actionLoadingMessage = null) }
                        _events.send(ServicesUiEvent.ShowSuccess(UiText.Resource(R.string.passengers_registered)))
                    }
                    is Resource.Error -> {
                        _uiState.update { it.copy(actionLoadingMessage = null) }
                        _events.send(ServicesUiEvent.ShowError(UiText.Dynamic(resource.message)))
                    }
                }
            }
        }
    }

    override fun removePassenger() {
        viewModelScope.launch {
            _uiState.update { it.copy(actionLoadingMessage = UiText.Resource(R.string.passengers_descending)) }

            removePassengerUseCase(legacyServiceId).collect { resource ->
                when (resource) {
                    is Resource.Loading -> Unit
                    is Resource.Success -> {
                        _uiState.update { it.copy(boardedPassengers = resource.data, actionLoadingMessage = null) }
                        _events.send(ServicesUiEvent.ShowSuccess(UiText.Resource(R.string.passengers_descended)))
                    }
                    is Resource.Error -> {
                        _uiState.update { it.copy(actionLoadingMessage = null) }
                        _events.send(ServicesUiEvent.ShowError(UiText.Dynamic(resource.message)))
                    }
                }
            }
        }
    }
}
