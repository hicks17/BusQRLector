package jsapps.qr.lector.presentation.screens.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.domain.usecases.auth.LoginUseCase
import jsapps.qr.lector.domain.usecases.auth.SendOtpUseCase
import jsapps.qr.lector.domain.usecases.auth.ValidOtpUseCase
import jsapps.qr.lector.domain.usecases.session.SaveUserSessionUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class LogInScreenVM @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val sendOtpUseCase: SendOtpUseCase,
    private val validOtpUseCase: ValidOtpUseCase,
    private val saveUserSessionUseCase: SaveUserSessionUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(LogInScreenState())
    val uiState = _uiState.asStateFlow()

    fun onUsernameChange(username: String) {
        val digitsOnly = username.filter { it.isDigit() }.take(10)
        _uiState.update { state ->
            state.copy(
                username = digitsOnly,
                enableLogIn = digitsOnly.length == 10 && state.password.isNotBlank()
            )
        }
    }

    fun onPasswordChange(password: String) {
        _uiState.update { state ->
            state.copy(
                password = password,
                enableLogIn = state.username.length == 10 && password.isNotBlank()
            )
        }
    }

    fun onShowPasswordChange() {
        _uiState.update { it.copy(showPassword = !it.showPassword) }
    }

    fun onLogIn() {
        loginUseCase(_uiState.value.username, _uiState.value.password)
            .onEach { resource ->
                if (resource is Resource.Success) {
                    // Persistimos la sesión (mockeada) para no volver a pedir login
                    // cada vez que se abra la app: la próxima vez basta con el jwt guardado.
                    saveUserSessionUseCase(resource.data)
                }
                _uiState.update { state ->
                    when (resource) {
                        is Resource.Loading -> state.copy(isLoading = true, error = null)
                        is Resource.Success -> state.copy(
                            isLoading = false,
                            success = resource.data,
                            isLoggedIn = true,
                            password = "",
                            phone = "",
                            username = ""
                        )
                        is Resource.Error -> state.copy(isLoading = false, error = resource.message)
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    // ---------- Recuperación de contraseña (OTP) ----------

    fun openRecoveryDialog() {
        _uiState.update {
            it.copy(
                loginStep = LoginStep.RECOVERY_SEND_OTP,
                phone = "",
                otpCode = "",
                otpRequestId = null,
                enableOtpRequest = false,
                enableVerifyOtp = false,
                error = null
            )
        }
    }

    fun dismissRecoveryDialog() {
        if (_uiState.value.isLoading) return // no se puede cerrar mientras hace loading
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

    fun onPhoneChange(phone: String) {
        val digitsOnly = phone.filter { it.isDigit() }
        _uiState.update {
            it.copy(
                phone = digitsOnly,
                enableOtpRequest = digitsOnly.isNotBlank()
            )
        }
    }

    fun onOtpCodeChange(code: String) {
        val digitsOnly = code.filter { it.isDigit() }.take(4)
        _uiState.update {
            it.copy(
                otpCode = digitsOnly,
                enableVerifyOtp = digitsOnly.length == 4
            )
        }
    }

    fun onSendOtp() {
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
                        is Resource.Error -> state.copy(isLoading = false, error = resource.message)
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun onValidateOtp() {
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
                            infoMessage = "Se ha mandado la contraseña a tu celular"
                        )
                        is Resource.Error -> state.copy(isLoading = false, error = resource.message)
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun consumeError() {
        _uiState.update { it.copy(error = null) }
    }

    fun consumeInfoMessage() {
        _uiState.update { it.copy(infoMessage = null) }
    }

    // El ViewModel vive mientras dure la Activity (no se recrea al volver a LogInScreen
    // tras un logout), así que hay que apagar isLoggedIn una vez consumido; si no,
    // al volver a esta pantalla el LaunchedEffect de éxito se dispararía de nuevo.
    fun consumeLoginSuccess() {
        _uiState.update { it.copy(isLoggedIn = false) }
    }
}
