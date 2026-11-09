package jsapps.qr.lector.feature.auth.presentation.login

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import jsapps.qr.lector.presentation.theme.BusQRLectorTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LogInContentTest {

    @get:Rule
    val compose = createComposeRule()

    private class RecordingActions : LogInActions {
        var logInClicks = 0
        override fun onEmployeeNumberChange(value: String) = Unit
        override fun onPinChange(value: String) = Unit
        override fun onCompanyNumberChange(value: String) = Unit
        override fun onShowPinChange() = Unit
        override fun onLogIn() { logInClicks++ }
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

    private fun show(state: LogInScreenState, actions: LogInActions = RecordingActions()) {
        compose.setContent {
            BusQRLectorTheme(dynamicColor = false) {
                LogInContent(state = state, actions = actions, onCreatePassword = {})
            }
        }
    }

    @Test
    fun enterIsDisabledUntilEmployeeNumberAndPinAreValid() {
        show(LogInScreenState(employeeNumber = "MTY-OP01", pin = "12"))
        compose.onNodeWithText("Entrar").assertIsNotEnabled()
    }

    @Test
    fun enterSubmits() {
        val actions = RecordingActions()
        show(LogInScreenState(employeeNumber = "MTY-OP01", pin = "1234"), actions)

        compose.onNodeWithText("Entrar").assertIsEnabled().performClick()

        assertEquals(1, actions.logInClicks)
    }

    @Test
    fun companyFieldAppearsAfterEmpresaRequerida() {
        show(
            LogInScreenState(
                employeeNumber = "ALI-OP1",
                pin = "1234",
                companyRequiredMessage = "El número de empleado existe en varias empresas; manda empresa_id",
            )
        )
        compose.onNodeWithText("Número de empresa").assertIsDisplayed()
        compose.onNodeWithText("El número de empleado existe en varias empresas; manda empresa_id").assertIsDisplayed()
        compose.onNodeWithText("Entrar").assertIsNotEnabled()
    }

    @Test
    fun closedSessionNoticeShowsTheServerMessage() {
        show(LogInScreenState(sessionNotice = "La sesión fue cerrada o el acceso a la app está desactivado"))
        compose.onNodeWithText("Tu sesión se cerró").assertIsDisplayed()
        compose.onNodeWithText("La sesión fue cerrada o el acceso a la app está desactivado").assertIsDisplayed()
    }
}
