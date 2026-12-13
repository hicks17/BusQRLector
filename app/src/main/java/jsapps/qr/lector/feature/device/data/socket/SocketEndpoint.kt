package jsapps.qr.lector.feature.device.data.socket

import jsapps.qr.lector.core.network.ServerUrlSettings
import jsapps.qr.lector.core.session.SessionManager
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** URL base sin `/app` (la de Ajustes en dev) y token de la sesión actual. */
data class SocketEndpoint(val baseUrl: String, val token: String)

fun interface SocketEndpointProvider {
    /** null sin sesión. */
    suspend fun current(): SocketEndpoint?
}

class SessionSocketEndpointProvider @Inject constructor(
    private val sessionManager: SessionManager,
    private val serverUrlSettings: ServerUrlSettings,
) : SocketEndpointProvider {
    override suspend fun current(): SocketEndpoint? {
        val session = sessionManager.currentSession() ?: return null
        return SocketEndpoint(serverUrlSettings.effectiveUrl.first(), session.token)
    }
}
