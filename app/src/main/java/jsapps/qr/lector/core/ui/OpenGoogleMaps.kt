package jsapps.qr.lector.core.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

private const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

/** Abre [url] en Google Maps o, si no está instalado, en el navegador. @return false si no hay con qué abrirlo. */
fun Context.openInGoogleMaps(url: String): Boolean {
    val intent = Intent(Intent.ACTION_VIEW, url.toUri())
    return tryStart(Intent(intent).setPackage(GOOGLE_MAPS_PACKAGE)) || tryStart(intent)
}

private fun Context.tryStart(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
}
