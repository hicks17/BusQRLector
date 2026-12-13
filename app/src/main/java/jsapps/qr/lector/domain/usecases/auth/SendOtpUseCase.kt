package jsapps.qr.lector.domain.usecases.auth

import jsapps.qr.lector.domain.repository.PasswordRecoveryRepository
import javax.inject.Inject

class SendOtpUseCase @Inject constructor(
    private val authRepository: PasswordRecoveryRepository
) {

    operator fun invoke(phone: String) = authRepository.sendOtp(phone)

}