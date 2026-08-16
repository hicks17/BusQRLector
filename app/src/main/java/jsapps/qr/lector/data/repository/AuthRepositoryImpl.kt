package jsapps.qr.lector.data.repository

import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.data.mapper.toDomain
import jsapps.qr.lector.data.model.LoginRequestDto
import jsapps.qr.lector.data.model.SendOtpRequestDto
import jsapps.qr.lector.data.model.ValidOtpRequestDto
import jsapps.qr.lector.data.remote.AuthService
import jsapps.qr.lector.data.remote.safeApiCall
import jsapps.qr.lector.domain.model.AuthSession
import jsapps.qr.lector.domain.model.OtpRequest
import jsapps.qr.lector.domain.repository.AuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val authService: AuthService
) : AuthRepository {

    override fun login(username: String, password: String): Flow<Resource<AuthSession>> = flow {
        emit(Resource.Loading)
        delay(1500) // Simulando carga
        emit(
            Resource.Success(
                AuthSession(
                    token = "mock-token-123",
                    userId = 1,
                    userName = username,
                    driverId = 1,
                    unitId = 1,
                    clientId = 1,
                    clientName = "Cliente Demo"
                )
            )
        )

        /* 👇 cuando exista el backend, descomenta esto y borra el bloque de arriba:
        emit(
            safeApiCall(
                apiCall = { authService.login(LoginRequestDto(username, password)) },
                mapper = { it.toDomain() }
            )
        )
        */
    }

    override fun sendOtp(phone: String): Flow<Resource<OtpRequest>> = flow {
        emit(Resource.Loading)
        delay(1500) // Simulando carga
        emit(
            Resource.Success(
                OtpRequest(
                    requestId = "mock-request-id",
                    expiresIn = 300
                )
            )
        )

        /* 👇 cuando exista el backend, descomenta esto y borra el bloque de arriba:
        emit(
            safeApiCall(
                apiCall = { authService.sendOtp(SendOtpRequestDto(phone)) },
                mapper = { it.toDomain() }
            )
        )
        */
    }

    override fun validOtp(requestId: String, code: String): Flow<Resource<AuthSession>> = flow {
        emit(Resource.Loading)
        delay(1500) // Simulando carga
        emit(
            Resource.Success(
                AuthSession(
                    token = "mock-token-123",
                    userId = 1,
                    userName = "mock-user",
                    driverId = 1,
                    unitId = 1,
                    clientId = 1,
                    clientName = "Cliente Demo"
                )
            )
        )

        /* 👇 cuando exista el backend, descomenta esto y borra el bloque de arriba:
        emit(
            safeApiCall(
                apiCall = { authService.validOtp(ValidOtpRequestDto(requestId, code)) },
                mapper = { it.toDomain() }
            )
        )
        */
    }

    // No se usa todavía en ningún flujo de la app: queda lista para cuando se
    // implemente la validación/refresco automático del token al abrir la app.
    override fun refreshToken(token: String): Flow<Resource<AuthSession>> = flow {
        emit(Resource.Loading)
        delay(1000) // Simulando carga
        emit(
            Resource.Success(
                AuthSession(
                    token = "mock-token-123",
                    userId = 1,
                    userName = "mock-user",
                    driverId = 1,
                    unitId = 1,
                    clientId = 1,
                    clientName = "Cliente Demo"
                )
            )
        )

        /* 👇 cuando exista el backend, descomenta esto y borra el bloque de arriba:
        emit(
            safeApiCall(
                apiCall = { authService.refreshToken(RefreshTokenRequestDto(token)) },
                mapper = { it.toDomain() }
            )
        )
        */
    }
}
