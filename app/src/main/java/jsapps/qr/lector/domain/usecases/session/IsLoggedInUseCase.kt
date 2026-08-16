package jsapps.qr.lector.domain.usecases.session

import jsapps.qr.lector.domain.repository.UserDataRepository
import javax.inject.Inject

// Determina si se puede saltar la pantalla de login: simplemente revisa si hay
// un jwt guardado en local, sin validarlo contra el backend.
class IsLoggedInUseCase @Inject constructor(
    private val userDataRepository: UserDataRepository
) {

    suspend operator fun invoke(): Boolean = userDataRepository.getUserData().isLoggedIn

}
