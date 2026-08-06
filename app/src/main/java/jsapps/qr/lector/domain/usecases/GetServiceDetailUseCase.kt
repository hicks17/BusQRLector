package jsapps.qr.lector.domain.usecases

import jsapps.qr.lector.domain.repository.ServicesRepository
import javax.inject.Inject

class GetServiceDetailUseCase @Inject constructor(
    private val repository: ServicesRepository
){
    operator fun invoke(serviceId: Int) = repository.getService(serviceId)
}
