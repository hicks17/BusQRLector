package jsapps.qr.lector.data.remote

import jsapps.qr.lector.data.model.AddPassengerQrRequestDto
import jsapps.qr.lector.data.model.AddPassengerRequestDto
import jsapps.qr.lector.data.model.ApiResponse
import jsapps.qr.lector.data.model.PassengerCountDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.PATCH
import retrofit2.http.PUT
import retrofit2.http.Path

interface PassengersApi {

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
