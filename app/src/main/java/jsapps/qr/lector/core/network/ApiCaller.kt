package jsapps.qr.lector.core.network

import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.core.common.isSessionInvalid
import jsapps.qr.lector.core.session.SessionEndReason
import jsapps.qr.lector.core.session.SessionManager
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Frontera de errores de red: nada de Retrofit/OkHttp sale de aquí. Un 401 de sesión (SIN_TOKEN,
 * TOKEN_INVALIDO, SESION_CERRADA) cierra la sesión global y la UI regresa al login.
 */
@Singleton
class ApiCaller @Inject constructor(
    private val sessionManager: SessionManager,
    private val json: Json,
) {

    suspend fun <T> call(endSessionOnUnauthorized: Boolean = true, block: suspend () -> T): AppResult<T> =
        try {
            AppResult.Success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            val error = e.toDataError(json)
            if (endSessionOnUnauthorized && e is HttpException && error is DataError.Server && error.isSessionInvalid) {
                e.bearerToken()?.let { requestToken ->
                    sessionManager.end(SessionEndReason.Expired(error.message), expectedToken = requestToken)
                }
            }
            AppResult.Failure(error)
        }
}
