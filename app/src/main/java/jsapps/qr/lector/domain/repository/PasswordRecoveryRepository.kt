package jsapps.qr.lector.domain.repository

import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.domain.model.AuthSession
import jsapps.qr.lector.domain.model.OtpRequest
import kotlinx.coroutines.flow.Flow

// Recuperación de contraseña por OTP: función heredada sin endpoint en /app/*; se conectará en una versión futura.
interface PasswordRecoveryRepository {

    fun sendOtp(phone: String): Flow<Resource<OtpRequest>>

    fun validOtp(requestId: String, code: String): Flow<Resource<AuthSession>>

}
