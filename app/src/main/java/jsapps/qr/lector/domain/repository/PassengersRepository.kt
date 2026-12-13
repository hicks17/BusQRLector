package jsapps.qr.lector.domain.repository

import jsapps.qr.lector.core.Resource
import kotlinx.coroutines.flow.Flow

// Registro de pasajeros a bordo (QR / manual / descenso): función heredada sin endpoint en la API /app;
// se conectará en una versión futura.
interface PassengersRepository {

    fun addPassengerWithQr(serviceId: Int, passengerId: Int, lat: Double, lng: Double): Flow<Resource<Int>>

    fun addPassengerWithoutQr(serviceId: Int, lat: Double, lng: Double): Flow<Resource<Int>>

    fun removePassenger(serviceId: Int): Flow<Resource<Int>>

}
