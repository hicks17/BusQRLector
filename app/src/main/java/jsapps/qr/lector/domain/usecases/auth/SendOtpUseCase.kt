package jsapps.qr.lector.domain.usecases.auth

import jsapps.qr.lector.domain.repository.AuthRepository
import javax.inject.Inject

class SendOtpUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {

    operator fun invoke(phone: String) = authRepository.sendOtp(phone)

}