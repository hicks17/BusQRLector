package jsapps.qr.lector.feature.trips.data.remote

import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Se manda el cuerpo guardado en la cola tal cual. La respuesta no se lee: cualquier 2xx (incluido `ya_registrado: true`)
 * es éxito y después se recarga el viaje para tener las horas que guardó el servidor.
 */
interface TripActionsApi {

    @POST("app/viajes/{id}/confirmar")
    suspend fun confirm(@Path("id") tripId: Long, @Body body: JsonObject)

    @POST("app/viajes/{id}/inicio-recorrido")
    suspend fun startRoute(@Path("id") tripId: Long, @Body body: JsonObject)

    @POST("app/viajes/{id}/paradas/{stopId}")
    suspend fun arriveAtStop(@Path("id") tripId: Long, @Path("stopId") stopId: Long, @Body body: JsonObject)

    @POST("app/viajes/{id}/finalizar")
    suspend fun finish(@Path("id") tripId: Long, @Body body: JsonObject)

    /** 201 `{ id }`. No es idempotente. */
    @POST("app/viajes/{id}/notas")
    suspend fun addNote(@Path("id") tripId: Long, @Body body: JsonObject)

    /** 201 `{ viaje_incidencia_id?, incidente_id? }`. No es idempotente. */
    @POST("app/viajes/{id}/incidencias")
    suspend fun reportIncident(@Path("id") tripId: Long, @Body body: JsonObject)
}
