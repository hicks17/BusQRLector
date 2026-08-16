package jsapps.qr.lector.domain.usecases

import jsapps.qr.lector.domain.repository.ServicesRepository
import javax.inject.Inject

class AddPassengerWithoutQrUseCase @Inject constructor(
    private val repository: ServicesRepository
) {
    operator fun invoke(serviceId: Int, lat: Double, lng: Double) =
        repository.addPassengerWithoutQr(serviceId, lat, lng)
}
