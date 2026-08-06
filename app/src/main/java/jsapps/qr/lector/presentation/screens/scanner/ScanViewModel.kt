package jsapps.qr.lector.presentation.screens.scanner

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import jsapps.qr.lector.presentation.screens.scanner.ScannerState
import jsapps.qr.lector.core.helpers.LocationHelper
import jsapps.qr.lector.presentation.screens.scanner.ScanPayload
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ScanViewModel @Inject constructor(
    //private val processScanUseCase: ProcessScanUseCase,
    private val locationHelper: LocationHelper
) : ViewModel() {

    private val _state = MutableStateFlow<ScannerState>(ScannerState.SearchingQR)
    val state = _state.asStateFlow()

    private val processedCodes = mutableSetOf<String>()

    fun processQrCode(qrCode: String, serviceId: String) {
        // 1. Validar si ya se procesó en esta sesión para evitar duplicados
        if (processedCodes.contains(qrCode)) return

        // 2. Si el estado actual es "Validando", ignorar nuevos escaneos
        if (_state.value is ScannerState.ValidatingQR) return

        viewModelScope.launch {
            _state.value = ScannerState.ValidatingQR

            // 3. Obtener ubicación actual
            val location = locationHelper.getCurrentLocation()

            val payload = ScanPayload(
                qrCode = qrCode,
                serviceId = serviceId,
                latitude = location?.latitude ?: 0.0,
                longitude = location?.longitude ?: 0.0
            )
            Log.d("ScanViewModel", "Payload: $payload")

            delay(2000)
            _state.value = ScannerState.ScanResult(isValid = true, message = "Pasajero registrado")
            delay(2000)
            _state.value = ScannerState.SearchingQR

            /*when (val result = processScanUseCase(payload)) {
                is Resource.Success<*> -> {
                    // Si el servidor confirma el registro, lo añadimos a la lista de "ya procesados"
                    processedCodes.add(qrCode)
                    _state.value = ScannerState.ScanResult(isValid = true)

                    // Después de 2 segundos, volvemos a modo búsqueda para permitir el siguiente
                    delay(2000)
                    _state.value = ScannerState.SearchingQR
                }

                is Resource.Error -> {
                    _state.value =
                        ScannerState.ScanResult(isValid = false, message = result.message)
                    delay(3000)
                    _state.value = ScannerState.SearchingQR
                }
            }*/
        }
    }
}