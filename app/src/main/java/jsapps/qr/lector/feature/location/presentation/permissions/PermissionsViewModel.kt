package jsapps.qr.lector.feature.location.presentation.permissions

import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import jsapps.qr.lector.core.device.DeviceStatus
import jsapps.qr.lector.core.device.DeviceStatusReader
import jsapps.qr.lector.core.session.SecureStore
import jsapps.qr.lector.feature.location.service.TrackingCoordinator
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PermissionsUiState(
    val step: PermissionStep = PermissionStep.SUMMARY,
    val status: DeviceStatus = DeviceStatus(),
    val disclosureAccepted: Boolean = false,
    val guide: ManufacturerGuide = ManufacturerGuide.OTHER,
)

@HiltViewModel
class PermissionsViewModel @Inject constructor(
    private val deviceStatusReader: DeviceStatusReader,
    private val secureStore: SecureStore,
    private val trackingCoordinator: TrackingCoordinator,
) : ViewModel() {

    private val skipped = MutableStateFlow(emptySet<PermissionStep>())
    private val guide = ManufacturerGuide.from(Build.MANUFACTURER.orEmpty())

    private val _closeEvents = Channel<Unit>(Channel.BUFFERED)
    val closeEvents = _closeEvents.receiveAsFlow()

    val uiState: StateFlow<PermissionsUiState> = combine(
        deviceStatusReader.status,
        secureStore.locationDisclosureAccepted,
        skipped,
    ) { status, accepted, skipped ->
        PermissionsUiState(
            step = PermissionSteps.next(status, accepted, skipped),
            status = status,
            disclosureAccepted = accepted,
            guide = guide,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PermissionsUiState(guide = guide))

    fun refresh() {
        deviceStatusReader.refresh()
        // El diálogo de permisos no detiene la Activity (no hay onStart al volver): si ya hay viaje iniciado, el
        // servicio se arranca aquí en cuanto el permiso existe.
        trackingCoordinator.onAppForeground()
    }

    fun onAcceptDisclosure() {
        viewModelScope.launch { secureStore.setLocationDisclosureAccepted() }
    }

    /** Desde el resumen: volver a mostrar el aviso destacado antes de pedir ubicación. */
    fun onAcceptDisclosureFromSummary() {
        skipped.update { it - PermissionStep.DISCLOSURE - PermissionStep.LOCATION - PermissionStep.BACKGROUND_LOCATION }
    }

    fun onSkip(step: PermissionStep) {
        skipped.update { it + step }
    }

    /** Si el operador negó el permiso se avanza; el resumen y el indicador rojo lo vuelven a ofrecer. */
    fun onSystemResult(step: PermissionStep) {
        val status = deviceStatusReader.refresh()
        trackingCoordinator.onAppForeground()
        val granted = when (step) {
            PermissionStep.NOTIFICATIONS -> status.notificationsEnabled
            PermissionStep.LOCATION -> status.fineLocation
            PermissionStep.BACKGROUND_LOCATION -> status.backgroundLocation
            PermissionStep.BATTERY -> status.ignoringBatteryOptimizations
            PermissionStep.DISCLOSURE, PermissionStep.SUMMARY -> true
        }
        if (!granted) onSkip(step)
    }

    fun onFinish() {
        viewModelScope.launch {
            secureStore.setPermissionsOnboardingDone()
            _closeEvents.send(Unit)
        }
    }
}
