package jsapps.qr.lector.presentation.screens.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import jsapps.qr.lector.presentation.screens.login.LogInScreenState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LogInScreenVM : ViewModel() {

    private val _uiState = MutableStateFlow(LogInScreenState())
    val uiState = _uiState.asStateFlow()

    fun onUsernameChange(username: String) {
        _uiState.value = _uiState.value.copy(username = username)
    }

    fun onPasswordChange(password: String) {
        _uiState.value = _uiState.value.copy(password = password)

        if (_uiState.value.username.isNotBlank() && password.isNotBlank()) {
            _uiState.value = _uiState.value.copy(enableLogIn = true)
        } else {
            _uiState.value = _uiState.value.copy(enableLogIn = false)
        }
    }

    fun onShowPasswordChange() {
        _uiState.value = _uiState.value.copy(showPassword = !_uiState.value.showPassword)
    }

    fun onLogIn() {
        _uiState.value = _uiState.value.copy(isLoading = true)
        // Perform login logic here
        // Simulating a delay for demonstration purposes
        viewModelScope.launch {
            delay(2000)
        }
        _uiState.value = _uiState.value.copy(isLoading = false, isLoggedIn = true)
    }
}