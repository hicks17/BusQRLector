package jsapps.qr.lector.domain.usecases

import jsapps.qr.lector.domain.repository.ServicesRepository
import javax.inject.Inject

class RemovePassengerUseCase @Inject constructor(
    private val repository: ServicesRepository
) {
    operator fun invoke(serviceId: Int) = repository.removePassenger(serviceId)
}
