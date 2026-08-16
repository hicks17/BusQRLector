package jsapps.qr.lector.data.remote

import jsapps.qr.lector.data.model.ActionServiceDataDto
import jsapps.qr.lector.data.model.AddPassengerQrRequestDto
import jsapps.qr.lector.data.model.AddPassengerRequestDto
import jsapps.qr.lector.data.model.ApiResponse
import jsapps.qr.lector.data.model.PassengerCountDto
import jsapps.qr.lector.data.model.ServiceDetailDto
import jsapps.qr.lector.data.model.ServicesDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.PUT
import retrofit2.http.Path

interface ServicesApi {

    @GET("api/services/driver/{id}")
    suspend fun getServicesByDriver(@Path("id") driverId: Int): Response<ApiResponse<List<ServicesDto>>>

    @GET("api/services/{id}")
    suspend fun getService(@Path("id") serviceId: Int): Response<ApiResponse<ServiceDetailDto>>

    @PATCH("api/services/{id}/start")
    suspend fun startService(@Path("id") serviceId: Int): Response<ApiResponse<ActionServiceDataDto>>

    @PATCH("api/services/{id}/confirm")
    suspend fun confirmService(@Path("id") serviceId: Int): Response<ApiResponse<ActionServiceDataDto>>

    @PATCH("api/services/{id}/open")
    suspend fun openService(@Path("id") serviceId: Int): Response<ApiResponse<ActionServiceDataDto>>

    @PATCH("api/services/{id}/finish")
    suspend fun finishService(@Path("id") serviceId: Int): Response<ApiResponse<ActionServiceDataDto>>

    @PATCH("api/services/{id}/close")
    suspend fun closeService(@Path("id") serviceId: Int): Response<ApiResponse<ActionServiceDataDto>>

    @PUT("api/services/{id}/passenger/qr")
    suspend fun addPassengerWithQr(
        @Path("id") serviceId: Int,
        @Body request: AddPassengerQrRequestDto
    ): Response<ApiResponse<PassengerCountDto>>

    @PUT("api/services/{id}/passenger/manual")
    suspend fun addPassengerWithoutQr(
        @Path("id") serviceId: Int,
        @Body request: AddPassengerRequestDto
    ): Response<ApiResponse<PassengerCountDto>>

    @PATCH("api/services/{id}/passenger/descend")
    suspend fun removePassenger(@Path("id") serviceId: Int): Response<ApiResponse<PassengerCountDto>>

}