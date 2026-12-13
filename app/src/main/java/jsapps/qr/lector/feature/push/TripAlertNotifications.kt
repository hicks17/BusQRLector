package jsapps.qr.lector.feature.push

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import jsapps.qr.lector.R
import jsapps.qr.lector.TripLaunch
import jsapps.qr.lector.feature.push.data.UnconfirmedTripPush
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Canal y notificación "Viaje no confirmado". Con la app en segundo plano la muestra Android con los textos del servidor
 * en este mismo canal; con la app abierta FCM no la muestra y la arma [show].
 */
@Singleton
class TripAlertNotifications @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val manager = NotificationManagerCompat.from(context)

    /** Debe existir antes de que llegue el primer push: el servidor lo nombra en `android.notification.channel_id`. */
    fun createChannel() {
        manager.createNotificationChannel(
            // Importancia 5 (MAX): Android la trata como HIGH, con aviso emergente, sonido y vibración.
            NotificationChannelCompat.Builder(CHANNEL_TRIP_UNCONFIRMED, NotificationManagerCompat.IMPORTANCE_MAX)
                .setName(context.getString(R.string.channel_trip_unconfirmed_name))
                .setDescription(context.getString(R.string.channel_trip_unconfirmed_description))
                .setVibrationEnabled(true)
                .build()
        )
    }

    fun show(push: UnconfirmedTripPush) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val body = push.body ?: context.getString(R.string.trip_unconfirmed_push_body)
        val notification = NotificationCompat.Builder(context, CHANNEL_TRIP_UNCONFIRMED)
            .setSmallIcon(R.drawable.ic_stat_trip_alert)
            .setColor(ContextCompat.getColor(context, R.color.notification_accent))
            .setContentTitle(push.title ?: context.getString(R.string.trip_unconfirmed_push_title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(TripLaunch.pendingIntent(context, push.tripId))
            .build()
        // Un aviso por viaje: si el servidor lo repite, reemplaza al anterior en lugar de apilarse.
        manager.notify(TAG, push.tripId.hashCode(), notification)
    }

    companion object {
        const val CHANNEL_TRIP_UNCONFIRMED = "trip_unconfirmed"
        const val TAG = "trip_unconfirmed"
    }
}
