package jsapps.qr.lector

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import jsapps.qr.lector.core.device.DeviceStatusReader
import jsapps.qr.lector.feature.device.data.ClockSkewMonitor
import jsapps.qr.lector.feature.location.service.TrackingCoordinator
import jsapps.qr.lector.feature.location.service.TrackingNotifications
import jsapps.qr.lector.work.SyncTriggers
import org.maplibre.android.MapLibre
import org.maplibre.android.WellKnownTileServer
import javax.inject.Inject

@HiltAndroidApp
class QRLectorApp : Application(), Configuration.Provider {
    @Inject
    lateinit var workerFactory: HiltWorkerFactory // esto sí existe, es la clase no la anotación

    @Inject
    lateinit var syncTriggers: SyncTriggers

    @Inject
    lateinit var trackingCoordinator: TrackingCoordinator

    @Inject
    lateinit var trackingNotifications: TrackingNotifications

    @Inject
    lateinit var deviceStatusReader: DeviceStatusReader

    @Inject
    lateinit var clockSkewMonitor: ClockSkewMonitor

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
        trackingNotifications.createChannels()
        deviceStatusReader.watchLocationProviders()
        clockSkewMonitor.watchTimeChanges(this)
        syncTriggers.start()
        // Reanuda el servicio si el proceso murió con un viaje iniciado (en primer plano; si no, al abrir la app).
        trackingCoordinator.start()
    }

}