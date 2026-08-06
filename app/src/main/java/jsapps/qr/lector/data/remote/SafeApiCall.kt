package jsapps.qr.lector.data.remote

import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.data.model.ApiResponse
import retrofit2.HttpException

import retrofit2.Response
import java.io.IOException


suspend fun <T, R> safeApiCall(
    apiCall: suspend () -> Response<ApiResponse<T>>,
    mapper: (T) -> R
): Resource<R> {
    return try {
        val response = apiCall()
        val body = response.body()
        if (response.isSuccessful && body?.success == true && body.data != null) {
            Resource.Success(mapper(body.data))
        } else {
            Resource.Error(body?.message ?: "Error desconocido", body?.code ?: response.code())
        }
    } catch (e: HttpException) {
        Resource.Error("Error de servidor", e.code())
    } catch (e: IOException) {
        Resource.Error("Sin conexión a internet")
    }
}