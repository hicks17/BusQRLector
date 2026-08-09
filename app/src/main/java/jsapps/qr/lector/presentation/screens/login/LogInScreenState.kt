package jsapps.qr.lector.presentation.screens.login

import jsapps.qr.lector.domain.model.AuthSession

enum class LoginStep {
    LOGIN,              // Pantalla normal de usuario/contraseña
    RECOVERY_SEND_OTP,  // Paso para ingresar usuario y solicitar el OTP al WhatsApp
    RECOVERY_VERIFY_OTP // Paso para ingresar el código recibido y validar
}

data class LogInScreenState(
    // Datos de Login
    val username: String = "",
    val password: String = "",
    val showPassword: Boolean = false,

    // Datos de Recuperación (OTP)
    val phone: String = "",
    val otpCode: String = "",
    val otpRequestId: String? = null,
    val loginStep: LoginStep = LoginStep.LOGIN,

    // Estados de UI
    val isLoading: Boolean = false,
    val error: String? = null,
    val infoMessage: String? = null, // Para avisar "OTP enviado al WhatsApp"

    // Habilitación de botones
    val enableLogIn: Boolean = false,
    val enableOtpRequest: Boolean = false,
    val enableVerifyOtp: Boolean = false,

    // Resultados
    val success: AuthSession? = null,
    val isLoggedIn: Boolean = false
)
