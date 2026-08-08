package jsapps.qr.lector.data.remote

import jsapps.qr.lector.data.model.ApiResponse
import jsapps.qr.lector.data.model.AuthSessionDto
import jsapps.qr.lector.data.model.LoginRequestDto
import jsapps.qr.lector.data.model.OtpRequestDto
import jsapps.qr.lector.data.model.SendOtpRequestDto
import jsapps.qr.lector.data.model.ValidOtpRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthService {

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequestDto): Response<ApiResponse<AuthSessionDto>>

    @POST("api/auth/otp/send")
    suspend fun sendOtp(@Body request: SendOtpRequestDto): Response<ApiResponse<OtpRequestDto>>

    @POST("api/auth/otp/validate")
    suspend fun validOtp(@Body request: ValidOtpRequestDto): Response<ApiResponse<AuthSessionDto>>

}