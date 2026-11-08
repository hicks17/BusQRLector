package jsapps.qr.lector.data.repository

import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.data.mapper.toDomain

import jsapps.qr.lector.data.remote.ServicesApi
import jsapps.qr.lector.data.remote.safeApiCall
import jsapps.qr.lector.domain.model.ActionServiceResponse
import jsapps.qr.lector.domain.model.Service
import jsapps.qr.lector.domain.model.Stop
import jsapps.qr.lector.domain.repository.ServicesRepository
import jsapps.qr.lector.domain.usecases.ServiceAction
import jsapps.qr.lector.presentation.screens.services.ServiceCardModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.maplibre.android.geometry.LatLng
import java.time.Instant
import javax.inject.Inject

class ServicesRepositoryImpl @Inject constructor(
    private val servicesApi: ServicesApi
) : ServicesRepository {

    val mockPolyline = listOf(
        LatLng(20.7236, -103.3848), // Av. Patria y Av. Acueducto
        LatLng(20.7218, -103.3822),
        LatLng(20.7195, -103.3799),
        LatLng(20.7170, -103.3781),
        LatLng(20.7148, -103.3760),
        LatLng(20.7125, -103.3742)  // cerca de Plaza Patria
    )

    val mockStops = listOf(
        Stop(id = 1, name = "Av. Patria y Av. Acueducto", eta = "08:50", lat = 20.7236, lng = -103.3848),
        Stop(id = 2, name = "Parada Ruiseñores", eta = "09:05", lat = 20.7195, lng = -103.3799),
        Stop(id = 3, name = "Plaza Patria", eta = "09:20", lat = 20.7125, lng = -103.3742)
    )

    private var mockPassengersCount = 0
    override fun getServicesByDriver(driverId: Int): Flow<Resource<List<ServiceCardModel>>> = flow {
        emit(Resource.Loading)
        delay(2000) // Simulando carga
        val mockData = listOf(
            ServiceCardModel(
                id = 1,
                routeId = 1,
                serviceTitle = "Plexus - Ruiseñores (Entrada T1)",
                clientName = "Plexus",
                startTime = "10:00",
                endTime = "12:00",
                status = 3
            ),
            ServiceCardModel(
                id = 2,
                routeId = 1,
                serviceTitle = "Plexus - Ruiseñores (Salida T1)",
                clientName = "Plexus",
                startTime = "13:00",
                endTime = "15:30",
                status = 2
            )
        )
        emit(Resource.Success(mockData))

        /* 👇 cuando exista el backend, descomenta esto y borra el bloque de arriba:
        emit(
            safeApiCall(
                apiCall = { apiService.getServicesByDriver(driverId, date.toString()) },
                mapper = { dtoList -> dtoList.map { it.toDomain() } }
            )
        )
        */
    }

    override fun getService(serviceId: Int): Flow<Resource<Service>> = flow {
        emit(Resource.Loading)
        delay(2000) // Simulando carga
        val mockData = Service(
            id = 12,
            routeId = 1,
            routeName = "Plexus - Ruisetos",
            turn = "Entrada T1",
            polyline = mockPolyline,
            startTime = "8:45",
            endTime = "10:00",
            appStartTime = null,
            appEndTime = null,
            appConfirmTime = null,
            appOpenTime = null,
            appFinishTime = null,
            isConfirmed = false,
            passengersCount = 0,
            serviceType = "Redondo",
            stops = mockStops,
        )
        emit(Resource.Success(mockData))


        /*emit(
            safeApiCall(
                apiCall = { apiService.getService(serviceId) },
                mapper = { it.toDomain() }
            )
        )*/
    }

    override fun startService(serviceId: Int): Flow<Resource<ActionServiceResponse>> = flow {
        emit(Resource.Loading)
        emit(
            safeApiCall(
                apiCall = { servicesApi.startService(serviceId) },
                mapper = { it.toDomain() }
            )
        )
    }

    override fun changeStatus(
        serviceId: Int,
        action: ServiceAction
    ): Flow<Resource<ActionServiceResponse>> = flow {
        emit(Resource.Loading)

        delay(2000) // Simulando carga
        val status = when (action) {
            ServiceAction.CONFIRM -> "Servicio confirmado"
            ServiceAction.OPEN -> "Servicio abierto, en traslado al inicio de la ruta"
            ServiceAction.START -> "Ruta iniciada"
            ServiceAction.END -> "Servicio finalizado"
            ServiceAction.FINISH -> "Servicio finalizado"
        }
        emit(Resource.Success(ActionServiceResponse(serviceId = serviceId, dateTime = Instant.now(), status = status)))
      /*  emit(
            safeApiCall(
                apiCall = {
                    // Aquí determinamos qué endpoint llamar según la acción
                    when (action) {
                        ServiceAction.CONFIRM -> apiService.confirmService(serviceId)
                        ServiceAction.OPEN -> apiService.openService(serviceId)
                        ServiceAction.START -> apiService.startService(serviceId)
                        ServiceAction.END -> apiService.closeService(serviceId)
                        ServiceAction.FINISH -> apiService.finishService(serviceId)
                    }
                },
                mapper = { it.toDomain() }
            )
        )*/
    }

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
                apiCall = { servicesApi.addPassengerWithQr(serviceId, AddPassengerQrRequestDto(passengerId, lat, lng)) },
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
                apiCall = { servicesApi.addPassengerWithoutQr(serviceId, AddPassengerRequestDto(lat, lng)) },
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
                apiCall = { servicesApi.removePassenger(serviceId) },
                mapper = { it.toDomain() }
            )
        )
        */
    }
}