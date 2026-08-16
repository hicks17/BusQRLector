package jsapps.qr.lector.domain.usecases.session

import jsapps.qr.lector.domain.repository.UserDataRepository
import javax.inject.Inject

class GetUserDataUseCase @Inject constructor(
    private val userDataRepository: UserDataRepository
) {

    suspend operator fun invoke() = userDataRepository.getUserData()

}
