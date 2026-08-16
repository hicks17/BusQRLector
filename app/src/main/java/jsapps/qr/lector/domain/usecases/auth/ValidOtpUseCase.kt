package jsapps.qr.lector.domain.usecases.auth

import jsapps.qr.lector.domain.repository.AuthRepository
import javax.inject.Inject

class ValidOtpUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {

    operator fun invoke(requestId: String, code: String) = authRepository.validOtp(requestId, code)

}