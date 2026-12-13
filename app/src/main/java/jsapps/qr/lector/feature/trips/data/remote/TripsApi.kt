package jsapps.qr.lector.feature.trips.data.remote

import jsapps.qr.lector.feature.trips.data.remote.dto.TripDto
import retrofit2.http.GET
import retrofit2.http.Query

interface TripsApi {

    /** Viajes de [date] (`YYYY-MM-DD`) más los del día anterior que siguen confirmados o iniciados. */
    @GET("app/viajes")
    suspend fun trips(@Query("fecha") date: String): List<TripDto>
}
