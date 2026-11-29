package jsapps.qr.lector.feature.push.data

import android.util.Log
import com.google.firebase.messaging.FirebaseMessaging
import jsapps.qr.lector.core.session.SessionEndListener
import jsapps.qr.lector.core.session.SessionEndReason
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/**
 * Al cerrar sesión se invalida el token: el servidor conserva el `push_token` del dispositivo aunque la sesión termine, y
 * si otro operador entra en este celular no debe recibir los avisos del anterior. El siguiente login registra uno nuevo.
 * Sin red puede fallar; queda a cargo del servidor no mandar avisos a sesiones cerradas.
 */
class PushTokenCleaner @Inject constructor() : SessionEndListener {

    override suspend fun onSessionEnded(reason: SessionEndReason) {
        try {
            withTimeoutOrNull(TIMEOUT_MS) { FirebaseMessaging.getInstance().deleteToken().await() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo invalidar el token de notificaciones: ${e::class.simpleName}")
        }
    }

    private companion object {
        const val TAG = "PushTokenCleaner"
        const val TIMEOUT_MS = 5_000L
    }
}
