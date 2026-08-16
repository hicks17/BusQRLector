package jsapps.qr.lector.domain.repository

import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.domain.model.AuthSession
import jsapps.qr.lector.domain.model.OtpRequest
import kotlinx.coroutines.flow.Flow

interface AuthRepository {

    fun login(username: String, password: String): Flow<Resource<AuthSession>>

    fun sendOtp(phone: String): Flow<Resource<OtpRequest>>

    fun validOtp(requestId: String, code: String): Flow<Resource<AuthSession>>

    // Valida el token actual contra el backend y devuelve una sesión con el jwt refrescado.
    // No se usa todavía en ningún flujo de la app.
    fun refreshToken(token: String): Flow<Resource<AuthSession>>

}
