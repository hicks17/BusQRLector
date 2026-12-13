package jsapps.qr.lector.feature.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import jsapps.qr.lector.core.common.ApplicationScope
import jsapps.qr.lector.feature.push.data.UnconfirmedTripPush
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Mensajes de FCM. Con la app en segundo plano Android muestra el aviso por su cuenta y este servicio no se entera; aquí
 * solo llegan los que reciben con la app abierta.
 */
@AndroidEntryPoint
class AppMessagingService : FirebaseMessagingService() {

    @Inject lateinit var handler: UnconfirmedTripPushHandler

    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onMessageReceived(message: RemoteMessage) {
        // Otros mensajes (p. ej. el ping de "Probar conexión") se ignoran: los contestan el latido y el socket.
        val push = UnconfirmedTripPush.parse(message.data, message.notification?.title, message.notification?.body) ?: return
        scope.launch { handler.handle(push) }
    }

    /**
     * El token solo se registra en el login (la API no tiene otra forma de actualizarlo). Si Firebase lo cambia, los avisos
     * vuelven a llegar con el siguiente login. Ver DECISIONES.md.
     */
    override fun onNewToken(token: String) = Unit
}
