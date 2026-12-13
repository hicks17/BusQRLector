package jsapps.qr.lector.feature.location.data.remote

import jsapps.qr.lector.feature.location.data.remote.dto.PositionsRequestDto
import jsapps.qr.lector.feature.location.data.remote.dto.PositionsResponseDto
import retrofit2.http.Body
import retrofit2.http.POST

interface PositionsApi {

    @POST("app/posiciones")
    suspend fun send(@Body body: PositionsRequestDto): PositionsResponseDto
}
