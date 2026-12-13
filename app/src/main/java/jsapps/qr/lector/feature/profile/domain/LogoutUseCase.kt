package jsapps.qr.lector.feature.profile.domain

import jsapps.qr.lector.feature.auth.domain.AuthRepository
import jsapps.qr.lector.feature.trips.domain.TripSync
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/**
 * Cerrar sesión (§4.7 y §10): si hay datos en cola se intenta enviarlos antes, sin esperar más de [FLUSH_TIMEOUT_MS] (sin
 * red no tiene caso). La navegación al login la hace MainActivity al ver la sesión cerrada.
 */
class LogoutUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val tripSync: TripSync,
) {
    suspend operator fun invoke(hasPendingData: Boolean) {
        if (hasPendingData) withTimeoutOrNull(FLUSH_TIMEOUT_MS) { tripSync.flushNow() }
        authRepository.logout()
    }

    companion object {
        const val FLUSH_TIMEOUT_MS = 10_000L
    }
}
