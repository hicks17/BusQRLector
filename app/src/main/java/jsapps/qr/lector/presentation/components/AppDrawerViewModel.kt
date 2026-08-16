package jsapps.qr.lector.presentation.components

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import jsapps.qr.lector.domain.usecases.session.LogoutUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppDrawerViewModel @Inject constructor(
    private val logoutUseCase: LogoutUseCase
) : ViewModel() {

    private val _showLogoutDialog = MutableStateFlow(false)
    val showLogoutDialog = _showLogoutDialog.asStateFlow()

    private val _isLoggingOut = MutableStateFlow(false)
    val isLoggingOut = _isLoggingOut.asStateFlow()

    fun onLogoutClick() {
        _showLogoutDialog.value = true
    }

    fun dismissLogoutDialog() {
        if (_isLoggingOut.value) return
        _showLogoutDialog.value = false
    }

    fun confirmLogout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            _isLoggingOut.value = true
            logoutUseCase()
            _isLoggingOut.value = false
            _showLogoutDialog.value = false
            onLoggedOut()
        }
    }
}
