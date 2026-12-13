package jsapps.qr.lector.feature.device.data

import jsapps.qr.lector.core.helpers.LocationHelper
import jsapps.qr.lector.feature.device.domain.PingFix
import jsapps.qr.lector.feature.device.domain.PingLocationProvider
import javax.inject.Inject

/** §8: "ubicación fresca (timeout ≈ 10 s; si falla, la última conocida; si no hay, lat/lng: null)". */
class FusedPingLocationProvider @Inject constructor(
    private val locationHelper: LocationHelper,
) : PingLocationProvider {

    override suspend fun current(): PingFix? {
        val location = locationHelper.getCurrentLocation(FRESH_TIMEOUT_MS) ?: locationHelper.getLastKnownLocation()
        return location
            ?.takeIf { it.latitude != 0.0 || it.longitude != 0.0 }
            ?.let { PingFix(it.latitude, it.longitude, if (it.hasAccuracy()) it.accuracy else null) }
    }

    private companion object {
        const val FRESH_TIMEOUT_MS = 10_000L
    }
}
