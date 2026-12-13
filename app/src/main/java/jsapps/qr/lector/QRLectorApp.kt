package jsapps.qr.lector

import android.app.Application
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import jsapps.qr.lector.core.common.ApplicationScope
import jsapps.qr.lector.core.device.DeviceStatusReader
import jsapps.qr.lector.feature.device.data.ClockSkewMonitor
import jsapps.qr.lector.feature.location.service.TrackingCoordinator
import jsapps.qr.lector.feature.location.service.TrackingNotifications
import jsapps.qr.lector.feature.push.TripAlertNotifications
import jsapps.qr.lector.work.SyncTriggers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.maplibre.android.LibraryLoader
import org.maplibre.android.MapLibre
import org.maplibre.android.WellKnownTileServer
import javax.inject.Inject

@HiltAndroidApp
class QRLectorApp : Application(), Configuration.Provider {
    @Inject
    lateinit var workerFactory: HiltWorkerFactory // esto sí existe, es la clase no la anotación

    // Lazy: construirlos arma red, base de datos y repositorios. Se hace en segundo plano para no frenar el primer frame.
    @Inject
    lateinit var syncTriggers: Lazy<SyncTriggers>

    @Inject
    lateinit var trackingCoordinator: Lazy<TrackingCoordinator>

    @Inject
    lateinit var trackingNotifications: TrackingNotifications

    @Inject
    lateinit var deviceStatusReader: DeviceStatusReader

    @Inject
    lateinit var clockSkewMonitor: ClockSkewMonitor

    @Inject
    lateinit var tripAlertNotifications: TripAlertNotifications

    @Inject
    @ApplicationScope
    lateinit var appScope: CoroutineScope

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(
            this,
            null, // no necesitas API key con OpenFreeMap
            WellKnownTileServer.MapLibre
        )
        // La librería nativa de MapLibre pesa varios MB y, sin esto, se carga en el hilo principal al abrir el primer mapa
        // (congela la pantalla del viaje). LibraryLoader.load() es synchronized: si el mapa llega antes, solo espera.
        appScope.launch {
            try {
                LibraryLoader.load()
            } catch (_: UnsatisfiedLinkError) {
                Log.w("QRLectorApp", "No se pudo precargar MapLibre; se cargará al abrir el mapa")
            }
        }
        // Los canales van primero: una notificación de FCM puede llegar en cuanto arranca el proceso.
        trackingNotifications.createChannels()
        tripAlertNotifications.createChannel()
        deviceStatusReader.watchLocationProviders()
        clockSkewMonitor.watchTimeChanges(this)
        appScope.launch {
            syncTriggers.get().start()
            // Reanuda el servicio si el proceso murió con un viaje iniciado (en primer plano; si no, al abrir la app).
            trackingCoordinator.get().start()
        }
    }

}
