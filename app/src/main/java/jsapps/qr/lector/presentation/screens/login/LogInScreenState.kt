package jsapps.qr.lector.presentation.screens.login

data class LogInScreenState(
    val username: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val isLoggedIn: Boolean = false,
    val error: String? = null,
    val showPassword: Boolean = false,
    val enableLogIn: Boolean = false
)