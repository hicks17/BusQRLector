package jsapps.qr.lector.core.device

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.annotation.CallSuper

/**
 * Base para receptores con `@AndroidEntryPoint`: Hilt inyecta en `onReceive` de la clase que genera, y desde Kotlin no se
 * puede llamar `super.onReceive` sobre el método abstracto de BroadcastReceiver.
 */
abstract class InjectableBroadcastReceiver : BroadcastReceiver() {
    @CallSuper
    override fun onReceive(context: Context, intent: Intent) = Unit
}
