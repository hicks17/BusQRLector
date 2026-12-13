package jsapps.qr.lector.feature.auth.presentation.login

import jsapps.qr.lector.core.ui.UiText

enum class LoginStep {
    LOGIN,
    RECOVERY_SEND_OTP,
    RECOVERY_VERIFY_OTP
}

data class LogInScreenState(
    val employeeNumber: String = "",
    val pin: String = "",
    val companyNumber: String = "",

    // Recuperación por OTP (función heredada sin endpoint todavía)
    val phone: String = "",
    val otpCode: String = "",
    val otpRequestId: String? = null,

    /** `message` del servidor tras `EMPRESA_REQUERIDA`; mientras no sea null se pide el número de empresa. */
    val companyRequiredMessage: String? = null,
    /** `message` del 401 que cerró la sesión anterior. */
    val sessionNotice: String? = null,
    val serverUrl: String = "",
    val canChangeServerUrl: Boolean = false,

    val showPin: Boolean = false,
    val loginStep: LoginStep = LoginStep.LOGIN,
    /** No null = diálogo de servidor abierto con este borrador. */
    val serverUrlDraft: String? = null,
    val serverUrlInvalid: Boolean = false,
    val isLoading: Boolean = false,
    val error: UiText? = null,
    val infoMessage: UiText? = null,
) {
    val isCompanyRequired: Boolean get() = companyRequiredMessage != null

    val canLogIn: Boolean
        get() = !isLoading &&
            employeeNumber.isNotBlank() &&
            pin.length >= MIN_PIN_LENGTH &&
            (!isCompanyRequired || (companyNumber.toLongOrNull() ?: 0L) > 0L)

    val enableOtpRequest: Boolean get() = phone.isNotBlank()

    val enableVerifyOtp: Boolean get() = otpCode.length == OTP_LENGTH

    companion object {
        // Reglas del esquema de login del servidor: numero_empleado 1–20, password (PIN) 4–100.
        const val MAX_EMPLOYEE_NUMBER_LENGTH = 20
        const val MIN_PIN_LENGTH = 4
        const val MAX_PIN_LENGTH = 100
        const val MAX_COMPANY_NUMBER_LENGTH = 10
        const val OTP_LENGTH = 4
    }
}
