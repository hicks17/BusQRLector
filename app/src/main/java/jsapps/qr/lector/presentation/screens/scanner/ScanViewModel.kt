package jsapps.qr.lector.presentation.screens.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.core.helpers.LocationHelper
import jsapps.qr.lector.domain.usecases.AddPassengerWithQrUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ScanViewModel @Inject constructor(
    private val locationHelper: LocationHelper,
    private val addPassengerWithQrUseCase: AddPassengerWithQrUseCase
) : ViewModel() {

    private val _state = MutableStateFlow<ScannerState>(ScannerState.SearchingQR)
    val state = _state.asStateFlow()

    private val processedCodes = mutableSetOf<String>()

    fun processQrCode(qrCode: String, serviceId: Int, onPassengerRegistered: (Int) -> Unit) {
        // 1. Validar si ya se procesó en esta sesión para evitar duplicados
        if (processedCodes.contains(qrCode)) return

        // 2. Si el estado actual es "Validando", ignorar nuevos escaneos
        if (_state.value is ScannerState.ValidatingQR) return

        // 3. El QR debe representar un id de pasajero numérico
        val passengerId = qrCode.trim().toIntOrNull()
        if (passengerId == null) {
            viewModelScope.launch {
                _state.value = ScannerState.ScanResult(isValid = false, message = "Código QR inválido")
                delay(2000)
                _state.value = ScannerState.SearchingQR
            }
            return
        }

        viewModelScope.launch {
            _state.value = ScannerState.ValidatingQR

            val location = locationHelper.getCurrentLocation()

            addPassengerWithQrUseCase(
                serviceId = serviceId,
                passengerId = passengerId,
                lat = location?.latitude ?: 0.0,
                lng = location?.longitude ?: 0.0
            ).collect { resource ->
                when (resource) {
                    is Resource.Loading -> Unit
                    is Resource.Success -> {
                        processedCodes.add(qrCode)
                        onPassengerRegistered(resource.data)
                        _state.value = ScannerState.ScanResult(isValid = true, message = "Pasajero registrado")
                        delay(2000)
                        _state.value = ScannerState.SearchingQR
                    }
                    is Resource.Error -> {
                        _state.value = ScannerState.ScanResult(isValid = false, message = resource.message)
                        delay(2000)
                        _state.value = ScannerState.SearchingQR
                    }
                }
            }
        }
    }
}
