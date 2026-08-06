package jsapps.qr.lector.domain.usecases

import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.domain.model.ActionServiceResponse
import jsapps.qr.lector.domain.repository.ServicesRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

enum class ServiceAction {
    CONFIRM, OPEN, START, END, FINISH
}

class ChangeServiceStatusUseCase @Inject constructor(
    private val repository: ServicesRepository
) {
    operator fun invoke(serviceId: Int, action: ServiceAction): Flow<Resource<ActionServiceResponse>> =
        repository.changeStatus(serviceId, action)
}