package jsapps.qr.lector.feature.auth.presentation.login

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import jsapps.qr.lector.presentation.theme.BusQRLectorTheme

internal object PreviewLogInActions : LogInActions {
    override fun onEmployeeNumberChange(value: String) = Unit
    override fun onPinChange(value: String) = Unit
    override fun onCompanyNumberChange(value: String) = Unit
    override fun onShowPinChange() = Unit
    override fun onLogIn() = Unit
    override fun consumeError() = Unit
    override fun consumeInfoMessage() = Unit
    override fun openServerUrlDialog() = Unit
    override fun onServerUrlDraftChange(value: String) = Unit
    override fun onSaveServerUrl() = Unit
    override fun onResetServerUrl() = Unit
    override fun dismissServerUrlDialog() = Unit
    override fun openRecoveryDialog() = Unit
    override fun dismissRecoveryDialog() = Unit
    override fun onPhoneChange(phone: String) = Unit
    override fun onOtpCodeChange(code: String) = Unit
    override fun onSendOtp() = Unit
    override fun onValidateOtp() = Unit
}

@Preview(name = "Claro", device = "spec:width=411dp,height=891dp")
@Preview(name = "Oscuro", device = "spec:width=411dp,height=891dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Chico", device = "spec:width=320dp,height=568dp")
@Composable
private fun LogInContentPreview() {
    BusQRLectorTheme(dynamicColor = false) {
        LogInContent(
            state = LogInScreenState(employeeNumber = "MTY-OP01", pin = "1234", canChangeServerUrl = true, serverUrl = "http://10.0.2.2:8020/"),
            actions = PreviewLogInActions,
            onCreatePassword = {},
        )
    }
}
