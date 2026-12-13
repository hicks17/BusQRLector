package jsapps.qr.lector.feature.auth.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import jsapps.qr.lector.R
import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.core.common.ApiErrorCode
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.core.network.ServerUrlSettings
import jsapps.qr.lector.core.session.SessionManager
import jsapps.qr.lector.core.session.SessionStatus
import jsapps.qr.lector.core.ui.UiText
import jsapps.qr.lector.core.ui.toUiText
import jsapps.qr.lector.domain.usecases.auth.SendOtpUseCase
import jsapps.qr.lector.domain.usecases.auth.ValidOtpUseCase
import jsapps.qr.lector.feature.auth.domain.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LogInScreenVM @Inject constructor(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager,
    private val serverUrlSettings: ServerUrlSettings,
    private val sendOtpUseCase: SendOtpUseCase,
    private val validOtpUseCase: ValidOtpUseCase,
) : ViewModel(), LogInActions {

    private val _uiState = MutableStateFlow(LogInScreenState(canChangeServerUrl = serverUrlSettings.isOverrideAllowed))
    val uiState = _uiState.asStateFlow()

    init {
        sessionManager.status
            .onEach { status ->
                if (status is SessionStatus.Inactive) _uiState.update { it.copy(sessionNotice = status.notice) }
            }
            .launchIn(viewModelScope)
        serverUrlSettings.effectiveUrl
            .onEach { url -> _uiState.update { it.copy(serverUrl = url) } }
            .launchIn(viewModelScope)
    }

    override fun onEmployeeNumberChange(value: String) {
        val normalized = value.filterNot(Char::isWhitespace).uppercase().take(LogInScreenState.MAX_EMPLOYEE_NUMBER_LENGTH)
        _uiState.update { state ->
            if (normalized == state.employeeNumber) state
            // Otro número de empleado puede no existir en varias empresas: se vuelve a preguntar al servidor.
            else state.copy(employeeNumber = normalized, companyRequiredMessage = null, companyNumber = "")
        }
    }

    override fun onPinChange(value: String) {
        _uiState.update { it.copy(pin = value.filter(Char::isDigit).take(LogInScreenState.MAX_PIN_LENGTH)) }
    }

    override fun onCompanyNumberChange(value: String) {
        _uiState.update { it.copy(companyNumber = value.filter(Char::isDigit).take(LogInScreenState.MAX_COMPANY_NUMBER_LENGTH)) }
    }

    override fun onShowPinChange() {
        _uiState.update { it.copy(showPin = !it.showPin) }
    }

    override fun onLogIn() {
        val state = _uiState.value
        if (!state.canLogIn) return
        val companyId = if (state.isCompanyRequired) state.companyNumber.toLongOrNull() else null
        sessionManager.clearNotice()
        _uiState.update { it.copy(isLoading = true, error = null, sessionNotice = null) }
        viewModelScope.launch {
            when (val result = authRepository.login(state.employeeNumber, state.pin, companyId)) {
                // La navegación reacciona al estado de sesión (MainActivity), no a este resultado.
                is AppResult.Success -> _uiState.update { it.copy(isLoading = false, pin = "") }
                is AppResult.Failure -> onLoginFailed(result.error)
            }
        }
    }

    private fun onLoginFailed(error: DataError) {
        _uiState.update { state ->
            if (error is DataError.Server && error.code == ApiErrorCode.COMPANY_REQUIRED) {
                state.copy(isLoading = false, companyRequiredMessage = error.message.orEmpty())
            } else {
                state.copy(isLoading = false, error = error.toUiText())
            }
        }
    }

    override fun consumeError() {
        _uiState.update { it.copy(error = null) }
    }

    override fun consumeInfoMessage() {
        _uiState.update { it.copy(infoMessage = null) }
    }

    override fun openServerUrlDialog() {
        if (!serverUrlSettings.isOverrideAllowed) return
        _uiState.update { it.copy(serverUrlDraft = it.serverUrl, serverUrlInvalid = false) }
    }

    override fun onServerUrlDraftChange(value: String) {
        _uiState.update { it.copy(serverUrlDraft = value.trim(), serverUrlInvalid = false) }
    }

    override fun onSaveServerUrl() {
        val draft = _uiState.value.serverUrlDraft ?: return
        viewModelScope.launch {
            val saved = serverUrlSettings.setOverride(draft.ifBlank { null })
            _uiState.update {
                if (saved) it.copy(serverUrlDraft = null, serverUrlInvalid = false) else it.copy(serverUrlInvalid = true)
            }
        }
    }

    override fun onResetServerUrl() {
        viewModelScope.launch {
            serverUrlSettings.setOverride(null)
            _uiState.update { it.copy(serverUrlDraft = null, serverUrlInvalid = false) }
        }
    }

    override fun dismissServerUrlDialog() {
        _uiState.update { it.copy(serverUrlDraft = null, serverUrlInvalid = false) }
    }

    override fun openRecoveryDialog() {
        _uiState.update {
            it.copy(
                loginStep = LoginStep.RECOVERY_SEND_OTP,
                phone = "",
                otpCode = "",
                otpRequestId = null,
                error = null
            )
        }
    }

    override fun dismissRecoveryDialog() {
        if (_uiState.value.isLoading) return
        _uiState.update {
            it.copy(
                loginStep = LoginStep.LOGIN,
                phone = "",
                otpCode = "",
                otpRequestId = null,
                error = null
            )
        }
    }

    override fun onPhoneChange(phone: String) {
        _uiState.update { it.copy(phone = phone.filter(Char::isDigit)) }
    }

    override fun onOtpCodeChange(code: String) {
        _uiState.update { it.copy(otpCode = code.filter(Char::isDigit).take(LogInScreenState.OTP_LENGTH)) }
    }

    override fun onSendOtp() {
        sendOtpUseCase(_uiState.value.phone)
            .onEach { resource ->
                _uiState.update { state ->
                    when (resource) {
                        is Resource.Loading -> state.copy(isLoading = true, error = null)
                        is Resource.Success -> state.copy(
                            isLoading = false,
                            otpRequestId = resource.data.requestId,
                            loginStep = LoginStep.RECOVERY_VERIFY_OTP
                        )
                        is Resource.Error -> state.copy(isLoading = false, error = UiText.Dynamic(resource.message))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    override fun onValidateOtp() {
        val requestId = _uiState.value.otpRequestId ?: return
        validOtpUseCase(requestId, _uiState.value.otpCode)
            .onEach { resource ->
                _uiState.update { state ->
                    when (resource) {
                        is Resource.Loading -> state.copy(isLoading = true, error = null)
                        is Resource.Success -> state.copy(
                            isLoading = false,
                            loginStep = LoginStep.LOGIN,
                            phone = "",
                            otpCode = "",
                            otpRequestId = null,
                            infoMessage = UiText.Resource(R.string.otp_password_sent)
                        )
                        is Resource.Error -> state.copy(isLoading = false, error = UiText.Dynamic(resource.message))
                    }
                }
            }
            .launchIn(viewModelScope)
    }
}
