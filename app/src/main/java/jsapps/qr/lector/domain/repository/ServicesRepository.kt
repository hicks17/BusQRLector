package jsapps.qr.lector.domain.repository

import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.data.model.ServicesDto
import jsapps.qr.lector.domain.model.ActionServiceResponse
import jsapps.qr.lector.domain.model.Service
import jsapps.qr.lector.domain.usecases.ServiceAction
import jsapps.qr.lector.presentation.screens.services.ServiceCardModel
import kotlinx.coroutines.flow.Flow

interface ServicesRepository {

    fun getServicesByDriver(driverId: Int): Flow<Resource<List<ServiceCardModel>>>

    fun getService(serviceId: Int): Flow<Resource<Service>>

    fun startService(serviceId: Int): Flow<Resource<ActionServiceResponse>>

    fun changeStatus(serviceId: Int, action: ServiceAction): Flow<Resource<ActionServiceResponse>>

}