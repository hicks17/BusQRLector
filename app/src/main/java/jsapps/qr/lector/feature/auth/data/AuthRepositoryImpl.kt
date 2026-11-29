package jsapps.qr.lector.feature.auth.data

import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.core.common.map
import jsapps.qr.lector.core.device.DeviceInfoProvider
import jsapps.qr.lector.core.network.ApiCaller
import jsapps.qr.lector.core.push.PushTokenProvider
import jsapps.qr.lector.core.session.Operator
import jsapps.qr.lector.core.session.SecureStore
import jsapps.qr.lector.core.session.SessionEndReason
import jsapps.qr.lector.core.session.SessionManager
import jsapps.qr.lector.feature.auth.data.mapper.toDomain
import jsapps.qr.lector.feature.auth.data.mapper.toSession
import jsapps.qr.lector.feature.auth.data.remote.AuthApi
import jsapps.qr.lector.feature.auth.data.remote.dto.LoginRequestDto
import jsapps.qr.lector.feature.auth.domain.AuthRepository
import jsapps.qr.lector.feature.auth.domain.OperatorProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.security.GeneralSecurityException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val api: AuthApi,
    private val apiCaller: ApiCaller,
    private val secureStore: SecureStore,
    private val sessionManager: SessionManager,
    private val deviceInfoProvider: DeviceInfoProvider,
    private val pushTokenProvider: PushTokenProvider,
) : AuthRepository {

    override suspend fun login(employeeNumber: String, pin: String, companyId: Long?): AppResult<Operator> {
        val deviceId = storage { secureStore.deviceId() } ?: return AppResult.Failure(DataError.Storage)
        val device = deviceInfoProvider.get()
        val body = LoginRequestDto(
            employeeNumber = employeeNumber.trim().uppercase(),
            password = pin,
            deviceId = deviceId,
            companyId = companyId,
            model = device.model,
            os = device.osName,
            osVersion = device.osVersion,
            appVersion = device.appVersion,
            // Para el aviso "Viaje no confirmado" (y el ping por FCM). Sin token se entra igual.
            pushToken = pushTokenProvider.current(),
        )
        return when (val result = apiCaller.call(endSessionOnUnauthorized = false) { api.login(body) }) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                val session = result.data.toSession()
                storage { sessionManager.start(session) } ?: return AppResult.Failure(DataError.Storage)
                AppResult.Success(session.operator)
            }
        }
    }

    override suspend fun logout() {
        // El servidor revoca la sesión; si no hay red, el siguiente login en este device_id invalida el token viejo.
        withTimeoutOrNull(LOGOUT_TIMEOUT_MS) {
            apiCaller.call(endSessionOnUnauthorized = false) { api.logout() }
        }
        sessionManager.end(SessionEndReason.LoggedOut)
    }

    override suspend fun fetchProfile(): AppResult<OperatorProfile> =
        apiCaller.call { api.me() }.map { dto ->
            // De aquí salen los feature flags de la empresa: cada consulta los actualiza.
            storage { secureStore.saveCompany(dto.id, dto.companyInfo?.toDomain()) }
            dto.toDomain()
        }

    private suspend fun <T> storage(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: IOException) {
        null
    } catch (_: GeneralSecurityException) {
        null
    }

    private companion object {
        const val LOGOUT_TIMEOUT_MS = 5_000L
    }
}
