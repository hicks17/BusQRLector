package jsapps.qr.lector.data.repository

import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.data.mapper.toDomain
import jsapps.qr.lector.data.model.AddPassengerQrRequestDto
import jsapps.qr.lector.data.model.AddPassengerRequestDto
import jsapps.qr.lector.data.remote.PassengersApi
import jsapps.qr.lector.data.remote.safeApiCall
import jsapps.qr.lector.domain.repository.PassengersRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class PassengersRepositoryImpl @Inject constructor(
    private val passengersApi: PassengersApi
) : PassengersRepository {

    private var mockPassengersCount = 0

    override fun addPassengerWithQr(
        serviceId: Int,
        passengerId: Int,
        lat: Double,
        lng: Double
    ): Flow<Resource<Int>> = flow {
        emit(Resource.Loading)
        delay(1500) // Simulando carga
        mockPassengersCount++
        emit(Resource.Success(mockPassengersCount))

        /* 👇 cuando exista el backend, descomenta esto y borra el bloque de arriba:
        emit(
            safeApiCall(
                apiCall = { passengersApi.addPassengerWithQr(serviceId, AddPassengerQrRequestDto(passengerId, lat, lng)) },
                mapper = { it.toDomain() }
            )
        )
        */
    }

    override fun addPassengerWithoutQr(
        serviceId: Int,
        lat: Double,
        lng: Double
    ): Flow<Resource<Int>> = flow {
        emit(Resource.Loading)
        delay(1500) // Simulando carga
        mockPassengersCount++
        emit(Resource.Success(mockPassengersCount))

        /* 👇 cuando exista el backend, descomenta esto y borra el bloque de arriba:
        emit(
            safeApiCall(
                apiCall = { passengersApi.addPassengerWithoutQr(serviceId, AddPassengerRequestDto(lat, lng)) },
                mapper = { it.toDomain() }
            )
        )
        */
    }

    override fun removePassenger(serviceId: Int): Flow<Resource<Int>> = flow {
        emit(Resource.Loading)
        delay(1500) // Simulando carga
        if (mockPassengersCount > 0) mockPassengersCount--
        emit(Resource.Success(mockPassengersCount))

        /* 👇 cuando exista el backend, descomenta esto y borra el bloque de arriba:
        emit(
            safeApiCall(
                apiCall = { passengersApi.removePassenger(serviceId) },
                mapper = { it.toDomain() }
            )
        )
        */
    }
}
