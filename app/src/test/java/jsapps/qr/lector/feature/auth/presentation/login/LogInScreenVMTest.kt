package jsapps.qr.lector.feature.auth.presentation.login

import app.cash.turbine.test
import jsapps.qr.lector.R
import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.core.common.ApiErrorCode
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.core.network.ServerUrlSettings
import jsapps.qr.lector.core.session.Operator
import jsapps.qr.lector.core.session.SessionEndReason
import jsapps.qr.lector.core.session.SessionManager
import jsapps.qr.lector.core.ui.UiText
import jsapps.qr.lector.domain.model.AuthSession
import jsapps.qr.lector.domain.model.OtpRequest
import jsapps.qr.lector.domain.repository.PasswordRecoveryRepository
import jsapps.qr.lector.domain.usecases.auth.SendOtpUseCase
import jsapps.qr.lector.domain.usecases.auth.ValidOtpUseCase
import jsapps.qr.lector.feature.auth.domain.AuthRepository
import jsapps.qr.lector.feature.auth.domain.OperatorProfile
import jsapps.qr.lector.testing.MainDispatcherRule
import jsapps.qr.lector.testing.testSecureStore
import jsapps.qr.lector.testing.testSession
import jsapps.qr.lector.testing.testSessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LogInScreenVMTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    @get:Rule
    val tmp = TemporaryFolder()

    private class FakeAuthRepository : AuthRepository {
        val results = ArrayDeque<AppResult<Operator>>()
        val calls = mutableListOf<Triple<String, String, Long?>>()

        override suspend fun login(employeeNumber: String, pin: String, companyId: Long?): AppResult<Operator> {
            calls += Triple(employeeNumber, pin, companyId)
            return results.removeFirst()
        }

        override suspend fun logout() = Unit

        override suspend fun fetchProfile(): AppResult<OperatorProfile> = AppResult.Failure(DataError.Unexpected)
    }

    private object NoOpRecovery : PasswordRecoveryRepository {
        override fun sendOtp(phone: String): Flow<Resource<OtpRequest>> = emptyFlow()
        override fun validOtp(requestId: String, code: String): Flow<Resource<AuthSession>> = emptyFlow()
    }

    private val repository = FakeAuthRepository()

    private fun viewModel(scope: CoroutineScope, sessionManager: SessionManager? = null): LogInScreenVM {
        val store = testSecureStore(scope, tmp.root)
        return LogInScreenVM(
            authRepository = repository,
            sessionManager = sessionManager ?: testSessionManager(store, scope),
            serverUrlSettings = ServerUrlSettings(store),
            sendOtpUseCase = SendOtpUseCase(NoOpRecovery),
            validOtpUseCase = ValidOtpUseCase(NoOpRecovery),
        )
    }

    private val operator = Operator(id = 1, employeeNumber = "MTY-OP01", name = "Juan", companyId = 1)

    private fun companyRequired() = AppResult.Failure(
        DataError.Server(409, ApiErrorCode.COMPANY_REQUIRED, "EMPRESA_REQUERIDA", "El número de empleado existe en varias empresas; manda empresa_id")
    )

    @Test
    fun `employee number is upper case without spaces and limited to 20`() = runTest {
        val vm = viewModel(backgroundScope)
        vm.onEmployeeNumberChange(" mty-op01 ")
        assertEquals("MTY-OP01", vm.uiState.value.employeeNumber)

        vm.onEmployeeNumberChange("a".repeat(30))
        assertEquals(20, vm.uiState.value.employeeNumber.length)
    }

    @Test
    fun `pin is numeric and login needs at least 4 digits`() = runTest {
        val vm = viewModel(backgroundScope)
        vm.onEmployeeNumberChange("MTY-OP01")
        vm.onPinChange("12a3")
        assertEquals("123", vm.uiState.value.pin)
        assertFalse(vm.uiState.value.canLogIn)

        vm.onPinChange("1234")
        assertTrue(vm.uiState.value.canLogIn)
    }

    @Test
    fun `successful login clears the pin`() = runTest {
        val vm = viewModel(backgroundScope)
        repository.results += AppResult.Success(operator)
        vm.onEmployeeNumberChange("MTY-OP01")
        vm.onPinChange("1234")

        vm.onLogIn()

        assertEquals(Triple("MTY-OP01", "1234", null), repository.calls.single())
        assertEquals("", vm.uiState.value.pin)
        assertFalse(vm.uiState.value.isLoading)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun `EMPRESA_REQUERIDA asks for the company number and retries with it`() = runTest {
        val vm = viewModel(backgroundScope)
        repository.results += companyRequired()
        repository.results += AppResult.Success(operator)
        vm.onEmployeeNumberChange("ALI-OP1")
        vm.onPinChange("1234")

        vm.onLogIn()

        val state = vm.uiState.value
        assertTrue(state.isCompanyRequired)
        assertEquals("El número de empleado existe en varias empresas; manda empresa_id", state.companyRequiredMessage)
        assertNull(state.error)
        assertFalse("falta el número de empresa", state.canLogIn)

        vm.onCompanyNumberChange("2x")
        vm.onLogIn()

        assertEquals(Triple("ALI-OP1", "1234", 2L), repository.calls.last())
    }

    @Test
    fun `changing the employee number forgets the company requirement`() = runTest {
        val vm = viewModel(backgroundScope)
        repository.results += companyRequired()
        vm.onEmployeeNumberChange("ALI-OP1")
        vm.onPinChange("1234")
        vm.onLogIn()

        vm.onEmployeeNumberChange("MTY-OP01")

        assertFalse(vm.uiState.value.isCompanyRequired)
        assertEquals("", vm.uiState.value.companyNumber)
    }

    @Test
    fun `server message is shown as is`() = runTest {
        val vm = viewModel(backgroundScope)
        repository.results += AppResult.Failure(
            DataError.Server(401, ApiErrorCode.INVALID_CREDENTIALS, "CREDENCIALES_INVALIDAS", "Número de empleado o contraseña incorrectos")
        )
        vm.onEmployeeNumberChange("MTY-OP01")
        vm.onPinChange("0000")

        vm.onLogIn()

        assertEquals(UiText.Dynamic("Número de empleado o contraseña incorrectos"), vm.uiState.value.error)
    }

    @Test
    fun `no connection uses the local text`() = runTest {
        val vm = viewModel(backgroundScope)
        repository.results += AppResult.Failure(DataError.NoConnection)
        vm.onEmployeeNumberChange("MTY-OP01")
        vm.onPinChange("1234")

        vm.onLogIn()

        assertEquals(UiText.Resource(R.string.error_no_connection), vm.uiState.value.error)
    }

    @Test
    fun `the 401 message from the previous session is shown on the login`() = runTest {
        val store = testSecureStore(backgroundScope, tmp.root)
        val sessionManager = testSessionManager(store, backgroundScope)
        sessionManager.start(testSession())
        val vm = LogInScreenVM(
            authRepository = repository,
            sessionManager = sessionManager,
            serverUrlSettings = ServerUrlSettings(store),
            sendOtpUseCase = SendOtpUseCase(NoOpRecovery),
            validOtpUseCase = ValidOtpUseCase(NoOpRecovery),
        )

        vm.uiState.test {
            sessionManager.end(SessionEndReason.Expired("La sesión fue cerrada o el acceso a la app está desactivado"))
            var state = awaitItem()
            while (state.sessionNotice == null) state = awaitItem()
            assertEquals("La sesión fue cerrada o el acceso a la app está desactivado", state.sessionNotice)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `invalid server url keeps the dialog open`() = runTest {
        val vm = viewModel(backgroundScope)
        vm.openServerUrlDialog()
        vm.onServerUrlDraftChange("10.0.2.2:8020")

        vm.onSaveServerUrl()

        assertTrue(vm.uiState.value.serverUrlInvalid)
        assertEquals("10.0.2.2:8020", vm.uiState.value.serverUrlDraft)
    }
}
