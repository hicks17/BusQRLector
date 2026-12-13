package jsapps.qr.lector.core.device

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.CopyOnWriteArrayList
import javax.inject.Inject
import javax.inject.Singleton

/** Red con internet según el sistema; además avisa a quien se suscriba cuando vuelve (vaciar colas, §9). */
@Singleton
class NetworkMonitor @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : NetworkChanges {
    private val _isOnline = MutableStateFlow(false)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _availableEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    override fun events(): SharedFlow<Unit> = _availableEvents.asSharedFlow()

    private val onAvailableListeners = CopyOnWriteArrayList<() -> Unit>()
    private var registered = false

    fun addOnAvailableListener(listener: () -> Unit) {
        onAvailableListeners += listener
    }

    fun start() {
        if (registered) return
        val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return
        _isOnline.value = connectivity.activeNetwork
            ?.let(connectivity::getNetworkCapabilities)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        connectivity.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                _isOnline.value = true
                onAvailableListeners.forEach { it() }
                _availableEvents.tryEmit(Unit)
            }

            override fun onLost(network: Network) {
                _isOnline.value = false
            }
        })
        registered = true
    }
}
