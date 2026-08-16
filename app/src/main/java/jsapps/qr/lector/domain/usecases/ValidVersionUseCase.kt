package jsapps.qr.lector.domain.usecases

import jsapps.qr.lector.domain.repository.GeneralRepository
import javax.inject.Inject

class ValidVersionUseCase @Inject constructor(
    private val generalRepository: GeneralRepository
) {

    operator fun invoke() = generalRepository.validVersion()

}
