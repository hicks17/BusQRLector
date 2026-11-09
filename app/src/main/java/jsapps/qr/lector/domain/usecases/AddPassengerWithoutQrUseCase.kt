package jsapps.qr.lector.domain.usecases

import jsapps.qr.lector.domain.repository.PassengersRepository
import javax.inject.Inject

class AddPassengerWithoutQrUseCase @Inject constructor(
    private val repository: PassengersRepository
) {
    operator fun invoke(serviceId: Int, lat: Double, lng: Double) =
        repository.addPassengerWithoutQr(serviceId, lat, lng)
}
