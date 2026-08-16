package jsapps.qr.lector.domain.usecases.session

import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.domain.repository.AuthRepository
import jsapps.qr.lector.domain.repository.UserDataRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

// Valida el jwt guardado contra el backend y, si sigue vigente, persiste el token
// refrescado. Todavía no se usa en ningún flujo de la app: quedará listo para
// cuando se agregue la revalidación automática de sesión al abrir la app.
class ValidateSessionUseCase @Inject constructor(
    private val userDataRepository: UserDataRepository,
    private val authRepository: AuthRepository
) {

    operator fun invoke(): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        val token = userDataRepository.getUserData().jwt
        if (token.isNullOrBlank()) {
            emit(Resource.Success(false))
            return@flow
        }

        var result: Resource<Boolean> = Resource.Success(false)
        authRepository.refreshToken(token).collect { resource ->
            when (resource) {
                is Resource.Loading -> Unit
                is Resource.Success -> {
                    userDataRepository.updateJwt(resource.data.token)
                    result = Resource.Success(true)
                }
                is Resource.Error -> result = resource
            }
        }
        emit(result)
    }

}
