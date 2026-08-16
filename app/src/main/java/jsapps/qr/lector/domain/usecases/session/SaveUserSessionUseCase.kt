package jsapps.qr.lector.domain.usecases.session

import jsapps.qr.lector.domain.model.AuthSession
import jsapps.qr.lector.domain.repository.UserDataRepository
import javax.inject.Inject

class SaveUserSessionUseCase @Inject constructor(
    private val userDataRepository: UserDataRepository
) {

    suspend operator fun invoke(session: AuthSession) = userDataRepository.saveSession(session)

}
