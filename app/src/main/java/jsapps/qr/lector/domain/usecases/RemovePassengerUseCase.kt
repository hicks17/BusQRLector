package jsapps.qr.lector.domain.usecases

import jsapps.qr.lector.domain.repository.PassengersRepository
import javax.inject.Inject

class RemovePassengerUseCase @Inject constructor(
    private val repository: PassengersRepository
) {
    operator fun invoke(serviceId: Int) = repository.removePassenger(serviceId)
}
