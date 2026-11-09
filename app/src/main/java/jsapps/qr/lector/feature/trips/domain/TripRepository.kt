package jsapps.qr.lector.feature.trips.domain

import jsapps.qr.lector.core.common.AppResult
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

/**
 * La UI lee siempre de Room; `refresh*` solo actualiza la caché desde el servidor. Los viajes que se observan ya traen
 * aplicadas las acciones en cola del operador ([TripOverlay]).
 */
interface TripRepository {

    fun observeDay(date: LocalDate): Flow<TripDay>

    fun observeTrip(tripId: Long): Flow<Trip?>

    /**
     * Viajes iniciados (`en_traslado` / `en_curso`) según el estado efectivo, cola incluida: con esto se enciende y se
     * apaga el servicio de ubicación (§6.1), también sin red.
     */
    fun observeActiveTrips(): Flow<List<Trip>>

    suspend fun refreshDay(date: LocalDate): AppResult<Unit>

    /** No hay endpoint de un solo viaje: se vuelve a pedir la fecha del viaje. */
    suspend fun refreshTrip(tripId: Long): AppResult<Unit>

    /**
     * Guarda la acción en la cola con [eventAt], la hora real del toque (no la del envío ni la de terminar de leer el
     * GPS). No la envía: eso lo hace la sincronización.
     */
    suspend fun submit(tripId: Long, command: TripCommand, eventAt: Instant): AppResult<Unit>

    fun observeRejectedActions(tripId: Long): Flow<List<PendingTripAction>>

    suspend fun dismissRejectedAction(actionId: Long)

    /** Acciones del operador que faltan por enviar (aviso de logout, indicador del GPS). */
    fun observePendingActionCount(): Flow<Int>
}
