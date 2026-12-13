package jsapps.qr.lector.core.push

/** Token de notificaciones push (FCM) que se registra en `POST /app/login` como `push_token`. null si no hay. */
fun interface PushTokenProvider {
    suspend fun current(): String?
}
