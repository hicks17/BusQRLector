package jsapps.qr.lector.feature.auth.data

import jsapps.qr.lector.core.session.Session
import jsapps.qr.lector.core.session.SessionStartListener
import jsapps.qr.lector.feature.auth.domain.AuthRepository
import javax.inject.Inject

/** La respuesta del login no trae la info de la empresa: se pide en cuanto hay sesión, sin frenar la navegación. */
class CompanyInfoRefreshOnLogin @Inject constructor(
    private val authRepository: AuthRepository,
) : SessionStartListener {
    override suspend fun onSessionStarted(session: Session) {
        authRepository.fetchProfile()
    }
}
