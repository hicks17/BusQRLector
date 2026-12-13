package jsapps.qr.lector.feature.auth.data.remote

import jsapps.qr.lector.core.network.MessageDto
import jsapps.qr.lector.core.network.PublicEndpoint
import jsapps.qr.lector.feature.auth.data.remote.dto.LoginRequestDto
import jsapps.qr.lector.feature.auth.data.remote.dto.LoginResponseDto
import jsapps.qr.lector.feature.auth.data.remote.dto.OperatorProfileDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface AuthApi {

    @PublicEndpoint
    @POST("app/login")
    suspend fun login(@Body body: LoginRequestDto): LoginResponseDto

    @POST("app/logout")
    suspend fun logout(): MessageDto

    @GET("app/yo")
    suspend fun me(): OperatorProfileDto
}
