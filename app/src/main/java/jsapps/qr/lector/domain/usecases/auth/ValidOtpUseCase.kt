package jsapps.qr.lector.domain.usecases.auth

import jsapps.qr.lector.domain.repository.PasswordRecoveryRepository
import javax.inject.Inject

class ValidOtpUseCase @Inject constructor(
    private val authRepository: PasswordRecoveryRepository
) {

    operator fun invoke(requestId: String, code: String) = authRepository.validOtp(requestId, code)

}