package jsapps.qr.lector.core.network

import jsapps.qr.lector.core.common.ApiErrorCode
import jsapps.qr.lector.core.common.DataError
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import java.io.InterruptedIOException

fun Throwable.toDataError(json: Json = NetworkJson): DataError = when (this) {
    is HttpException -> toServerError(json)
    // SocketTimeoutException y el callTimeout de OkHttp son InterruptedIOException
    is InterruptedIOException -> DataError.Timeout
    is IOException -> DataError.NoConnection
    is SerializationException, is IllegalArgumentException -> DataError.InvalidResponse
    else -> DataError.Unexpected
}

fun parseServerError(httpStatus: Int, body: String?, json: Json = NetworkJson): DataError.Server {
    val dto = body?.takeIf { it.isNotBlank() }?.let {
        try {
            json.decodeFromString(ApiErrorDto.serializer(), it)
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }
    return DataError.Server(
        httpStatus = httpStatus,
        code = ApiErrorCode.fromWire(dto?.codigo),
        rawCode = dto?.codigo,
        message = dto?.message?.takeIf { it.isNotBlank() },
    )
}

private fun HttpException.toServerError(json: Json): DataError.Server {
    val body = try {
        response()?.errorBody()?.string()
    } catch (_: IOException) {
        null
    }
    return parseServerError(code(), body, json)
}

internal fun HttpException.bearerToken(): String? =
    response()?.raw()?.request?.header(AuthInterceptor.HEADER)?.removePrefix(AuthInterceptor.BEARER_PREFIX)
