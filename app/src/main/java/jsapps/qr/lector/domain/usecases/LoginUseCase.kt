package jsapps.qr.lector.domain.usecases

import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.domain.model.AuthSession
import jsapps.qr.lector.domain.repository.AuthRepository
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {

    operator fun invoke(username: String, password: String) = authRepository.login(username, password)


}