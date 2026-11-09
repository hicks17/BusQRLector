package jsapps.qr.lector.feature.device.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import jsapps.qr.lector.core.common.MonotonicClock
import jsapps.qr.lector.feature.device.domain.ClockSkew
import jsapps.qr.lector.feature.device.domain.ServerClockReference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration

/**
 * Desfase del reloj del teléfono contra `hora_servidor` (§7). Se conserva en memoria: tras reiniciar el proceso se vuelve a
 * medir con el siguiente latido.
 */
@Singleton
class ClockSkewMonitor @Inject constructor(
    private val clock: Clock,
    private val monotonicClock: MonotonicClock,
) {
    @Volatile
    private var reference: ServerClockReference? = null
    private var receiverRegistered = false

    private val _skew = MutableStateFlow<Duration?>(null)

    /** null mientras no haya una `hora_servidor`. */
    val skew: StateFlow<Duration?> = _skew.asStateFlow()

    val isSkewed: Flow<Boolean> = skew.map(ClockSkew::isSkewed).distinctUntilChanged()

    /** [measuredAtElapsed]: punto medio de la petición en el reloj monotónico, para restar la mitad de la latencia. */
    fun onServerTime(serverTime: Instant, measuredAtElapsed: Long) {
        reference = ServerClockReference(serverTime.toEpochMilli(), measuredAtElapsed)
        recompute()
    }

    fun recompute() {
        _skew.value = reference?.let { ClockSkew.of(clock.millis(), it, monotonicClock.elapsedMillis()) }
    }

    /** Si el usuario corrige la fecha y hora, el aviso se actualiza sin esperar otro latido. */
    fun watchTimeChanges(context: Context) {
        if (receiverRegistered) return
        ContextCompat.registerReceiver(
            context,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    recompute()
                }
            },
            IntentFilter(Intent.ACTION_TIME_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        receiverRegistered = true
    }
}
