package jsapps.qr.lector.data.remote

import jsapps.qr.lector.data.model.ApiResponse
import jsapps.qr.lector.data.model.DriverDataDto
import jsapps.qr.lector.data.model.VersionCheckDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

interface GeneralApi {

    @GET("api/general/version/{version}")
    suspend fun validVersion(@Path("version") version: String): Response<ApiResponse<VersionCheckDto>>

    @GET("drivers/{id}/data")
    suspend fun getDriverData(@Path("id") driverId: Int): Response<ApiResponse<DriverDataDto>>

}
