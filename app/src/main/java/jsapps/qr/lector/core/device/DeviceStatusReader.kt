package jsapps.qr.lector.core.device

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lectura del estado del celular. Los permisos no avisan cuando cambian, así que se vuelve a leer cada vez que la app pasa
 * a primer plano (§6.3) y al cambiar el GPS desde el panel rápido.
 */
@Singleton
class DeviceStatusReader @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val _status = MutableStateFlow(read())
    val status: StateFlow<DeviceStatus> = _status.asStateFlow()

    private var providersReceiverRegistered = false

    fun refresh(): DeviceStatus = read().also { _status.value = it }

    /** El GPS se apaga sin pasar por la app: se escucha el cambio de proveedores. */
    fun watchLocationProviders() {
        if (providersReceiverRegistered) return
        ContextCompat.registerReceiver(
            context,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    refresh()
                }
            },
            IntentFilter(LocationManager.PROVIDERS_CHANGED_ACTION),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        providersReceiverRegistered = true
    }

    /** Nivel de batería para cada punto GPS (§6.2); barato, no relee permisos. */
    fun batteryLevel(): Int? = context.getSystemService(BatteryManager::class.java)
        ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        ?.takeIf { it in 0..100 }

    private fun granted(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private fun read(): DeviceStatus {
        val fine = granted(Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = granted(Manifest.permission.ACCESS_COARSE_LOCATION)
        val background = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        } else {
            fine || coarse
        }
        val locationManager = context.getSystemService(LocationManager::class.java)
        val power = context.getSystemService(PowerManager::class.java)
        val battery = context.getSystemService(BatteryManager::class.java)
        return DeviceStatus(
            fineLocation = fine,
            coarseLocation = coarse,
            backgroundLocation = background,
            notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled(),
            locationEnabled = locationManager?.let(LocationManagerCompat::isLocationEnabled) == true,
            ignoringBatteryOptimizations = power?.isIgnoringBatteryOptimizations(context.packageName) == true,
            batteryLevel = battery?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 },
            charging = battery?.isCharging,
        )
    }
}
