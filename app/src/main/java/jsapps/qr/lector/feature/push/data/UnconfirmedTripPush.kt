package jsapps.qr.lector.feature.push.data

/**
 * Aviso "Viaje no confirmado" que manda el servidor por FCM (DECISIONES.md, "Notificación de viaje no confirmado"):
 * `notification.title` / `notification.body` armados por el servidor y `data.viaje_id`.
 */
data class UnconfirmedTripPush(
    val tripId: Long,
    val title: String?,
    val body: String?,
) {
    companion object {
        const val DATA_TRIP_ID = "viaje_id"

        /** null si el mensaje no es este aviso (p. ej. el push de "Probar conexión", que trae `tipo` y `comando_id`). */
        fun parse(data: Map<String, String>, title: String?, body: String?): UnconfirmedTripPush? {
            val tripId = data[DATA_TRIP_ID]?.trim()?.toLongOrNull()?.takeIf { it > 0 } ?: return null
            return UnconfirmedTripPush(tripId, title?.takeIf { it.isNotBlank() }, body?.takeIf { it.isNotBlank() })
        }
    }
}
