package jsapps.qr.lector.domain.usecases.auth

import jsapps.qr.lector.domain.repository.AuthRepository
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {

    operator fun invoke(username: String, password: String) = authRepository.login(username, password)


}