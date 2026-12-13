package jsapps.qr.lector

import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/**
 * Abrir el detalle de un viaje desde una notificación. Se usa un intent explícito a [MainActivity] en lugar de un deep link:
 * ninguna otra app puede dispararlo y no hace falta exportar un filtro de URL.
 */
object TripLaunch {

    /** Extra de las notificaciones que arma la app (servicio de ubicación, "reanudar", aviso en primer plano). */
    const val EXTRA_TRIP_ID = "trip_id"

    /**
     * Con la app en segundo plano, Android muestra el push de FCM por su cuenta y al tocarlo abre [MainActivity] con los
     * `data` del mensaje como extras de texto: `viaje_id` llega así.
     */
    const val EXTRA_PUSH_TRIP_ID = "viaje_id"

    fun pendingIntent(context: Context, tripId: Long?): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            tripId?.let { putExtra(EXTRA_TRIP_ID, it) }
        }
        return PendingIntent.getActivity(
            context,
            tripId?.toInt() ?: 0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    /** El viaje a abrir y quita los extras para no volver a abrirlo al recrear la actividad. */
    fun consume(intent: Intent?): Long? {
        if (intent == null) return null
        val tripId = tripId(
            ownExtra = intent.getLongExtra(EXTRA_TRIP_ID, -1L),
            pushExtra = intent.getStringExtra(EXTRA_PUSH_TRIP_ID),
        )
        intent.removeExtra(EXTRA_TRIP_ID)
        intent.removeExtra(EXTRA_PUSH_TRIP_ID)
        return tripId
    }

    fun tripId(ownExtra: Long, pushExtra: String?): Long? =
        ownExtra.takeIf { it > 0 } ?: pushExtra?.trim()?.toLongOrNull()?.takeIf { it > 0 }
}
