package jsapps.qr.lector.feature.push.data

import com.google.firebase.messaging.FirebaseMessaging
import jsapps.qr.lector.core.push.PushTokenProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/**
 * El login no espera más de [TIMEOUT_MS] por el token: sin Play Services o sin red se entra sin notificaciones push (el
 * latido y el socket siguen funcionando).
 */
class FirebasePushTokenProvider @Inject constructor() : PushTokenProvider {

    override suspend fun current(): String? = try {
        withTimeoutOrNull(TIMEOUT_MS) { FirebaseMessaging.getInstance().token.await() }
            ?.takeIf { it.isNotBlank() && it.length <= MAX_LENGTH }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private companion object {
        const val TIMEOUT_MS = 3_000L

        /** Límite del esquema de login del servidor (`push_token` ≤ 300). */
        const val MAX_LENGTH = 300
    }
}
