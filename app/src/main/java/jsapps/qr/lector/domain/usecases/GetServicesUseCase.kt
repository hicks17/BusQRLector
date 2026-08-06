package jsapps.qr.lector.domain.usecases

import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.domain.repository.ServicesRepository
import jsapps.qr.lector.presentation.screens.services.ServiceCardModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class GetServicesUseCase @Inject constructor(
    private val repository: ServicesRepository
) {
    operator fun invoke(driverId: Int): Flow<Resource<List<ServiceCardModel>>> = repository.getServicesByDriver(driverId)
}