package jsapps.qr.lector.presentation.screens.serviceDetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.core.helpers.LocationHelper
import jsapps.qr.lector.domain.usecases.AddPassengerWithoutQrUseCase
import jsapps.qr.lector.domain.usecases.ChangeServiceStatusUseCase
import jsapps.qr.lector.domain.usecases.GetServiceDetailUseCase
import jsapps.qr.lector.domain.usecases.RemovePassengerUseCase
import jsapps.qr.lector.domain.usecases.ServiceAction
import jsapps.qr.lector.presentation.screens.serviceDetail.ServiceDetailScreenState
import jsapps.qr.lector.presentation.screens.services.ServicesUiEvent
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.maplibre.android.geometry.LatLng
import javax.inject.Inject

@HiltViewModel
class ServiceDetailVM @Inject constructor(
    private val getServiceDetailUseCase: GetServiceDetailUseCase,
    private val changeServiceStatusUseCase: ChangeServiceStatusUseCase,
    private val addPassengerWithoutQrUseCase: AddPassengerWithoutQrUseCase,
    private val removePassengerUseCase: RemovePassengerUseCase,
    private val locationHelper: LocationHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(ServiceDetailScreenState())
    val uiState = _uiState.asStateFlow()

    private val _events = Channel<ServicesUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()
    val routePoints: StateFlow<List<LatLng>> = uiState
        .map { it.service?.polyline ?: emptyList() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun loadService(serviceId: Int) {


        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            getServiceDetailUseCase(serviceId).collect { resource ->
                when (resource) {
                    is Resource.Loading -> Unit
                    is Resource.Success -> {
                        _uiState.update {
                            it.copy(service = resource.data, isLoading = false)
                        }
                    }
                    is Resource.Error -> {
                        _uiState.update { it.copy(isLoading = false) }
                        _events.send(ServicesUiEvent.ShowError(resource.message))
                    }
                }
            }
        }
    }

    fun updatePassengersCount(count: Int) {
        _uiState.update { it.copy(service = it.service?.copy(passengersCount = count)) }
    }

    fun addPassengerWithoutQr() {
        val serviceId = _uiState.value.service?.id ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(actionLoadingMessage = "Registrando pasajero sin QR") }
            val location = locationHelper.getCurrentLocation()

            addPassengerWithoutQrUseCase(
                serviceId = serviceId,
                lat = location?.latitude ?: 0.0,
                lng = location?.longitude ?: 0.0
            ).collect { resource ->
                when (resource) {
                    is Resource.Loading -> Unit
                    is Resource.Success -> {
                        _uiState.update { state ->
                            state.copy(
                                service = state.service?.copy(passengersCount = resource.data),
                                actionLoadingMessage = null
                            )
                        }
                        _events.send(ServicesUiEvent.ShowSuccess("Pasajero registrado correctamente"))
                    }
                    is Resource.Error -> {
                        _uiState.update { it.copy(actionLoadingMessage = null) }
                        _events.send(ServicesUiEvent.ShowError(resource.message))
                    }
                }
            }
        }
    }

    fun removePassenger() {
        val serviceId = _uiState.value.service?.id ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(actionLoadingMessage = "Registrando descenso") }

            removePassengerUseCase(serviceId).collect { resource ->
                when (resource) {
                    is Resource.Loading -> Unit
                    is Resource.Success -> {
                        _uiState.update { state ->
                            state.copy(
                                service = state.service?.copy(passengersCount = resource.data),
                                actionLoadingMessage = null
                            )
                        }
                        _events.send(ServicesUiEvent.ShowSuccess("Descenso registrado correctamente"))
                    }
                    is Resource.Error -> {
                        _uiState.update { it.copy(actionLoadingMessage = null) }
                        _events.send(ServicesUiEvent.ShowError(resource.message))
                    }
                }
            }
        }
    }

    fun changeStatus() {
        val currentService = _uiState.value.service ?: return

        val (action, loadingMessage, successMessage) = when {
            currentService.appConfirmTime == null ->
                Triple(ServiceAction.CONFIRM, "Confirmando servicio", "Servicio confirmado correctamente")
            currentService.appOpenTime == null ->
                Triple(ServiceAction.OPEN, "Abriendo viaje", "Viaje abierto con éxito")
            currentService.appStartTime == null ->
                Triple(ServiceAction.START, "Iniciando ruta", "Ruta iniciada")
            currentService.appEndTime == null ->
                Triple(ServiceAction.END, "Finalizando ruta", "Ruta finalizada")
            currentService.appFinishTime == null ->
                Triple(ServiceAction.FINISH, "Finalizando servicio", "Servicio completado")
            else -> return
        }
        val updateField = when(action) {
            ServiceAction.CONFIRM ->{ time: String, status: String -> currentService.copy(appConfirmTime = time, isConfirmed = true, status = status) }

            ServiceAction.OPEN -> { time: String, status: String -> currentService.copy(appOpenTime = time, status = status) }

            ServiceAction.START -> { time: String, status: String -> currentService.copy(appStartTime = time, status = status) }

            ServiceAction.END -> { time: String, status: String -> currentService.copy(appEndTime = time, status = status) }

            ServiceAction.FINISH -> { time: String, status: String -> currentService.copy(appFinishTime = time, status = status) }

            // ya está en el último estado, no hay nada que hacer
        }

        viewModelScope.launch {
            _uiState.update { it.copy(actionLoadingMessage = loadingMessage) }

            changeServiceStatusUseCase(currentService.id, action).collect { resource ->
                when (resource) {
                    is Resource.Loading -> Unit
                    is Resource.Success -> {
                        val time = resource.data.dateTime // ya viene del backend, no de LocalTime.now()
                        val status = resource.data.status

                        _uiState.update {
                            it.copy(
                                service = updateField(time.toString(), status),
                                actionLoadingMessage = null
                            )
                        }
                        _events.send(ServicesUiEvent.ShowSuccess(successMessage))
                    }
                    is Resource.Error -> {
                        _uiState.update { it.copy(actionLoadingMessage = null) }
                        // enviar evento de error (Channel, como vimos antes)
                        _events.send(ServicesUiEvent.ShowError(resource.message))
                    }
                }
            }
        }
    }
}