package jsapps.qr.lector.core.device

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class NetworkTypeReader @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    fun current(): String {
        val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return NetworkLabel.NONE
        val capabilities = connectivity.activeNetwork?.let(connectivity::getNetworkCapabilities)
        if (capabilities == null || !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            return NetworkLabel.NONE
        }
        return when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkLabel.WIFI
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkLabel.cellular(cellularSubtype(connectivity))
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkLabel.ETHERNET
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> NetworkLabel.VPN
            else -> NetworkLabel.OTHER
        }
    }

    /**
     * La generación (4g/5g) sin pedir READ_PHONE_STATE: `TelephonyManager.getDataNetworkType` lo exige desde Android 11 y
     * no vale un permiso peligroso más para un dato informativo. `NetworkInfo` está obsoleto pero sigue reportándolo.
     */
    @Suppress("DEPRECATION")
    private fun cellularSubtype(connectivity: ConnectivityManager): Int =
        connectivity.activeNetworkInfo?.subtype ?: 0
}
