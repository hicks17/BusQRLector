package jsapps.qr.lector.domain.usecases.session

import jsapps.qr.lector.domain.repository.UserDataRepository
import javax.inject.Inject

// Cierra sesión sin perder preferencias del dispositivo (p.ej. darkMode): solo limpia
// los datos de la sesión del usuario (jwt, userId, driverId, etc.).
class LogoutUseCase @Inject constructor(
    private val userDataRepository: UserDataRepository
) {

    suspend operator fun invoke() = userDataRepository.clearSession()

}
