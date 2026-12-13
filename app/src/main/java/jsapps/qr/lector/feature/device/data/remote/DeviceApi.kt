package jsapps.qr.lector.feature.device.data.remote

import jsapps.qr.lector.feature.device.data.remote.dto.CommandAnswerDto
import jsapps.qr.lector.feature.device.data.remote.dto.CommandAnswerResponseDto
import jsapps.qr.lector.feature.device.data.remote.dto.CommandsResponseDto
import jsapps.qr.lector.feature.device.data.remote.dto.HeartbeatRequestDto
import jsapps.qr.lector.feature.device.data.remote.dto.HeartbeatResponseDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface DeviceApi {

    @POST("app/latido")
    suspend fun heartbeat(@Body body: HeartbeatRequestDto): HeartbeatResponseDto

    @GET("app/comandos")
    suspend fun commands(): CommandsResponseDto

    @POST("app/comandos/{id}/respuesta")
    suspend fun answer(@Path("id") commandId: Long, @Body body: CommandAnswerDto): CommandAnswerResponseDto
}
