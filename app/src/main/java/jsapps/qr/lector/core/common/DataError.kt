package jsapps.qr.lector.core.common

sealed interface DataError {

    data object NoConnection : DataError

    data object Timeout : DataError

    /**
     * Respuesta HTTP no exitosa. [message] es el texto del servidor listo para mostrar al operador;
     * [rawCode] conserva el `codigo` tal cual aunque no esté en [ApiErrorCode] (p. ej. códigos nuevos del servidor).
     */
    data class Server(
        val httpStatus: Int,
        val code: ApiErrorCode,
        val rawCode: String?,
        val message: String?,
    ) : DataError

    data object InvalidResponse : DataError

    data object Storage : DataError

    data object Unexpected : DataError
}

val DataError.isRetryable: Boolean
    get() = when (this) {
        DataError.NoConnection, DataError.Timeout -> true
        is DataError.Server -> httpStatus >= 500
        else -> false
    }

val DataError.isSessionInvalid: Boolean
    get() = this is DataError.Server && httpStatus == 401 && code in ApiErrorCode.SESSION_CODES
