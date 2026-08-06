package jsapps.qr.lector.presentation.screens.services

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.domain.usecases.GetServicesUseCase
import jsapps.qr.lector.presentation.screens.services.ServicesScreenState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class ServicesViewModel  @Inject constructor(
    private val getServicesUseCase: GetServicesUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(ServicesScreenState(selectedDay = LocalDate.now()))
    val uiState = _uiState.asStateFlow()

    private val _events = Channel<ServicesUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()   // 👈 se consume UNA vez, no se re-emite

    init {
        loadServices()
    }

    private fun loadServices() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingServices = true) }

            getServicesUseCase(driverId = 1).collect { resource ->
                when (resource) {
                    is Resource.Loading -> Unit
                    is Resource.Success -> {
                        _uiState.update {
                            it.copy(services = resource.data, isLoadingServices = false)
                        }
                    }
                    is Resource.Error -> {
                        _uiState.update { it.copy(isLoadingServices = false) }
                        _events.send(ServicesUiEvent.ShowError(resource.message))
                    }
                }
            }
        }
    }



    fun changeSelectedDay(date: LocalDate) {
        _uiState.update { it.copy(selectedDate = date) }

    }
}