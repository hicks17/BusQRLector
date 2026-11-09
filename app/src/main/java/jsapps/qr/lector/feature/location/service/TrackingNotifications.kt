package jsapps.qr.lector.feature.location.service

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import jsapps.qr.lector.MainActivity
import jsapps.qr.lector.R
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TrackingNotifications @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val manager = NotificationManagerCompat.from(context)

    fun createChannels() {
        manager.createNotificationChannelsCompat(
            listOf(
                // Baja importancia: es persistente durante todo el viaje y no debe sonar (§6.2).
                NotificationChannelCompat.Builder(CHANNEL_TRACKING, NotificationManagerCompat.IMPORTANCE_LOW)
                    .setName(context.getString(R.string.channel_tracking_name))
                    .setDescription(context.getString(R.string.channel_tracking_description))
                    .build(),
                NotificationChannelCompat.Builder(CHANNEL_ALERTS, NotificationManagerCompat.IMPORTANCE_HIGH)
                    .setName(context.getString(R.string.channel_alerts_name))
                    .setDescription(context.getString(R.string.channel_alerts_description))
                    .build(),
            )
        )
    }

    /** "Transporte: compartiendo ubicación del viaje #252"; tocarla abre el detalle del viaje. */
    fun tracking(tripId: Long?): Notification =
        NotificationCompat.Builder(context, CHANNEL_TRACKING)
            .setSmallIcon(R.drawable.ic_stat_tracking)
            .setContentTitle(context.getString(R.string.tracking_notification_title))
            .setContentText(
                tripId?.let { context.getString(R.string.tracking_notification_text, it) }
                    ?: context.getString(R.string.tracking_notification_text_generic)
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openApp(tripId))
            .build()

    fun updateTracking(tripId: Long) = notify(TRACKING_NOTIFICATION_ID, tracking(tripId))

    /**
     * Plan B cuando el sistema no deja iniciar el servicio en segundo plano (p. ej. tras reiniciar sin permiso "todo el
     * tiempo"): tocar una notificación sí permite iniciarlo.
     */
    fun showResume(tripId: Long) = notify(
        RESUME_NOTIFICATION_ID,
        NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_tracking)
            .setContentTitle(context.getString(R.string.resume_notification_title))
            .setContentText(context.getString(R.string.resume_notification_text, tripId))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openApp(tripId))
            .build(),
    )

    fun cancelResume() = manager.cancel(RESUME_NOTIFICATION_ID)

    private fun notify(id: Int, notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        manager.notify(id, notification)
    }

    private fun openApp(tripId: Long?): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            tripId?.let { putExtra(MainActivity.EXTRA_TRIP_ID, it) }
        }
        return PendingIntent.getActivity(
            context,
            tripId?.toInt() ?: 0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    companion object {
        const val CHANNEL_TRACKING = "tracking"
        const val CHANNEL_ALERTS = "alerts"
        const val TRACKING_NOTIFICATION_ID = 1001
        const val RESUME_NOTIFICATION_ID = 1002
    }
}
