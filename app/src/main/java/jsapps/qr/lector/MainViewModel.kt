package jsapps.qr.lector

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import jsapps.qr.lector.core.device.DeviceStatusReader
import jsapps.qr.lector.core.session.SecureStore
import jsapps.qr.lector.core.session.SessionManager
import jsapps.qr.lector.core.session.SessionStatus
import jsapps.qr.lector.feature.auth.domain.AuthRepository
import jsapps.qr.lector.feature.device.data.RemoteCommandProcessor
import jsapps.qr.lector.feature.location.service.TrackingCoordinator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    secureStore: SecureStore,
    private val deviceStatusReader: DeviceStatusReader,
    private val trackingCoordinator: TrackingCoordinator,
    private val commandProcessor: RemoteCommandProcessor,
    private val authRepository: AuthRepository,
) : ViewModel() {

    val sessionStatus: StateFlow<SessionStatus> = sessionManager.status

    /** null mientras se lee el almacén: no abrir el asistente antes de saber si ya se completó. */
    val needsPermissionsOnboarding: StateFlow<Boolean?> = secureStore.permissionsOnboardingDone
        .map { done -> !done }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _tripToOpen = MutableStateFlow<Long?>(null)
    /** Viaje que pidió abrir la notificación del servicio o la de "reanudar". */
    val tripToOpen: StateFlow<Long?> = _tripToOpen.asStateFlow()

    fun openTrip(tripId: Long) {
        _tripToOpen.value = tripId
    }

    fun consumeTripToOpen() {
        _tripToOpen.value = null
    }

    /** §6.3: "Volver a revisar permisos cada vez que la app pasa a primer plano"; y reintentar el servicio si hace falta. */
    fun onAppForeground() {
        deviceStatusReader.refresh()
        trackingCoordinator.onAppForeground()
        // "Llamar GET /app/comandos al abrir la app" (§8).
        viewModelScope.launch {
            if (sessionManager.currentSession() != null) commandProcessor.pollPending()
        }
        // Trae la info de la empresa (feature flags); sin red se quedan los últimos valores.
        viewModelScope.launch {
            if (sessionManager.currentSession() != null) authRepository.fetchProfile()
        }
    }
}
