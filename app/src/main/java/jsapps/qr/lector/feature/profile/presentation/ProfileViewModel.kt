package jsapps.qr.lector.feature.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.device.DeviceInfoProvider
import jsapps.qr.lector.core.device.DeviceStatusReader
import jsapps.qr.lector.core.network.ServerUrlSettings
import jsapps.qr.lector.core.session.SecureStore
import jsapps.qr.lector.core.session.SessionManager
import jsapps.qr.lector.core.session.SessionStatus
import jsapps.qr.lector.core.ui.toUiText
import jsapps.qr.lector.feature.auth.domain.AuthRepository
import jsapps.qr.lector.feature.auth.domain.OperatorProfile
import jsapps.qr.lector.feature.location.presentation.permissions.ManufacturerGuide
import jsapps.qr.lector.feature.profile.domain.LogoutUseCase
import jsapps.qr.lector.feature.profile.domain.ObservePendingDataCountUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Perfil / Sesión (§4.7). */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val logout: LogoutUseCase,
    private val deviceStatusReader: DeviceStatusReader,
    sessionManager: SessionManager,
    secureStore: SecureStore,
    serverUrlSettings: ServerUrlSettings,
    deviceInfoProvider: DeviceInfoProvider,
    observePendingDataCount: ObservePendingDataCountUseCase,
) : ViewModel(), ProfileActions {

    private val deviceInfo = deviceInfoProvider.get()

    private val _uiState = MutableStateFlow(
        ProfileUiState(
            appVersion = deviceInfo.appVersion,
            batteryGuide = ManufacturerGuide.from(deviceInfo.manufacturer),
            device = deviceStatusReader.status.value,
        )
    )
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        sessionManager.status.filterIsInstance<SessionStatus.Active>()
            .onEach { active ->
                _uiState.update {
                    it.copy(
                        operatorName = it.operatorName ?: active.operator.name,
                        employeeNumber = it.employeeNumber ?: active.operator.employeeNumber,
                    )
                }
            }
            .launchIn(viewModelScope)
        deviceStatusReader.status.onEach { device -> _uiState.update { it.copy(device = device) } }.launchIn(viewModelScope)
        observePendingDataCount().onEach { count -> _uiState.update { it.copy(pendingData = count) } }.launchIn(viewModelScope)
        if (serverUrlSettings.isOverrideAllowed) {
            serverUrlSettings.effectiveUrl.onEach { url -> _uiState.update { it.copy(serverUrl = url) } }.launchIn(viewModelScope)
        }
        viewModelScope.launch {
            val deviceId = secureStore.deviceId()
            _uiState.update { it.copy(deviceId = deviceId) }
        }
        refresh()
    }

    override fun refresh() {
        if (_uiState.value.isRefreshing) return
        deviceStatusReader.refresh()
        _uiState.update { it.copy(isRefreshing = true) }
        viewModelScope.launch {
            when (val result = authRepository.fetchProfile()) {
                is AppResult.Success -> _uiState.update { it.withProfile(result.data) }
                // Sin red se queda lo del login; el error se muestra como aviso, no en lugar del perfil.
                is AppResult.Failure -> _uiState.update { it.copy(isRefreshing = false, profileError = result.error.toUiText()) }
            }
        }
    }

    override fun onShowBatteryGuide() = _uiState.update { it.copy(showBatteryGuide = true) }

    override fun onDismissBatteryGuide() = _uiState.update { it.copy(showBatteryGuide = false) }

    override fun onLogoutClick() = _uiState.update { it.copy(showLogoutDialog = true) }

    override fun onDismissLogout() = _uiState.update { if (it.isLoggingOut) it else it.copy(showLogoutDialog = false) }

    override fun onConfirmLogout() {
        if (_uiState.value.isLoggingOut) return
        _uiState.update { it.copy(isLoggingOut = true) }
        viewModelScope.launch {
            logout(hasPendingData = _uiState.value.pendingData > 0)
            _uiState.update { it.copy(isLoggingOut = false, showLogoutDialog = false) }
        }
    }

    private fun ProfileUiState.withProfile(profile: OperatorProfile) = copy(
        isRefreshing = false,
        profileError = null,
        operatorName = profile.name,
        employeeNumber = profile.employeeNumber,
        companyName = profile.companyName,
        unitName = profile.unitName,
        plates = profile.plates,
        lastHeartbeat = profile.lastHeartbeat,
    )
}
