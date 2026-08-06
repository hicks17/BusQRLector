package jsapps.qr.lector.presentation.screens.serviceDetail

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.domain.model.Service
import jsapps.qr.lector.domain.usecases.ChangeServiceStatusUseCase
import jsapps.qr.lector.domain.usecases.GetServiceDetailUseCase
import jsapps.qr.lector.domain.usecases.ServiceAction
import jsapps.qr.lector.presentation.screens.serviceDetail.ServiceDetailScreenState
import jsapps.qr.lector.presentation.screens.services.ServicesUiEvent
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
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
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class ServiceDetailVM @Inject constructor(
    private val getServiceDetailUseCase: GetServiceDetailUseCase,
    private val changeServiceStatusUseCase: ChangeServiceStatusUseCase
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

    fun addPassenger () {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    service = it.service?.copy(passengersCount = it.service.passengersCount + 1)
                )
            }
        }
    }

    fun changeStatus() {
        val currentService = _uiState.value.service ?: return

        val (action, successMessage) = when {
            currentService.appConfirmTime == null ->
                ServiceAction.CONFIRM to "Servicio confirmado correctamente"
            currentService.appOpenTime == null ->
                ServiceAction.OPEN to "Viaje abierto con éxito"
            currentService.appStartTime == null ->
                ServiceAction.START to "Ruta iniciada"
            currentService.appEndTime == null ->
                ServiceAction.END to "Ruta finalizada"
            currentService.appFinishTime == null ->
                ServiceAction.FINISH to "Servicio completado"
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
            _uiState.update { it.copy(isActionLoading = true) }

            changeServiceStatusUseCase(currentService.id, action).collect { resource ->
                when (resource) {
                    is Resource.Loading -> Unit
                    is Resource.Success -> {
                        val time = resource.data.dateTime // ya viene del backend, no de LocalTime.now()
                        val status = resource.data.status

                        _uiState.update {
                            it.copy(
                                service = updateField(time.toString(), status),
                                isActionLoading = false
                            )
                        }
                        _events.send(ServicesUiEvent.ShowSuccess(successMessage))
                    }
                    is Resource.Error -> {
                        _uiState.update { it.copy(isActionLoading = false) }
                        // enviar evento de error (Channel, como vimos antes)
                        _events.send(ServicesUiEvent.ShowError(resource.message))
                    }
                }
            }
        }
    }
}