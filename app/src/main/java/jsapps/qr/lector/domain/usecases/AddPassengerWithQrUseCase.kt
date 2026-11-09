package jsapps.qr.lector.domain.usecases

import jsapps.qr.lector.domain.repository.PassengersRepository
import javax.inject.Inject

class AddPassengerWithQrUseCase @Inject constructor(
    private val repository: PassengersRepository
) {
    operator fun invoke(serviceId: Int, passengerId: Int, lat: Double, lng: Double) =
        repository.addPassengerWithQr(serviceId, passengerId, lat, lng)
}
