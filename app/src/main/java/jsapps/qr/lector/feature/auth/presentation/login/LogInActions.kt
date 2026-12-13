package jsapps.qr.lector.feature.auth.presentation.login

import androidx.compose.runtime.Stable

@Stable
interface LogInActions {
    fun onEmployeeNumberChange(value: String)
    fun onPinChange(value: String)
    fun onCompanyNumberChange(value: String)
    fun onShowPinChange()
    fun onLogIn()
    fun consumeError()
    fun consumeInfoMessage()

    fun openServerUrlDialog()
    fun onServerUrlDraftChange(value: String)
    fun onSaveServerUrl()
    fun onResetServerUrl()
    fun dismissServerUrlDialog()

    fun openRecoveryDialog()
    fun dismissRecoveryDialog()
    fun onPhoneChange(phone: String)
    fun onOtpCodeChange(code: String)
    fun onSendOtp()
    fun onValidateOtp()
}
