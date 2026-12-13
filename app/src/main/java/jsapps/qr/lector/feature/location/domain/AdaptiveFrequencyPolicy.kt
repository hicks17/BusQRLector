package jsapps.qr.lector.feature.location.domain

import jsapps.qr.lector.core.common.GeoPoint
import jsapps.qr.lector.core.session.TrackingConfig

enum class TrackingMode { MOVING, STOPPED }

/** Petición al proveedor según el modo (tabla de §6.2). Los intervalos salen de `config` del login. */
data class LocationRequestSpec(
    val mode: TrackingMode,
    val highAccuracy: Boolean,
    val intervalMillis: Long,
    val minDistanceMeters: Float,
)

/**
 * Movimiento: ≥ 3 km/h, alta precisión cada `intervalo_movimiento_s`, ≈ 10 m. Detenido: < 3 km/h por más de 2 min,
 * precisión balanceada cada `intervalo_detenido_s`. Vuelve a Movimiento en cuanto un punto supera 3 km/h o se desplaza
 * más de 50 m. Con distancia mínima de 10 m el proveedor deja de mandar puntos al detenerse, por eso también hay [onTick].
 */
class AdaptiveFrequencyPolicy(private val config: TrackingConfig, startMillis: Long) {

    var mode: TrackingMode = TrackingMode.MOVING
        private set

    private var lastMovementMillis: Long = startMillis
    private var anchor: GeoPoint? = null

    val request: LocationRequestSpec get() = requestFor(mode)

    fun requestFor(mode: TrackingMode) = when (mode) {
        TrackingMode.MOVING -> LocationRequestSpec(
            mode = mode,
            highAccuracy = true,
            intervalMillis = config.movingIntervalSeconds.coerceAtLeast(1) * 1000L,
            minDistanceMeters = MOVING_MIN_DISTANCE_METERS,
        )
        TrackingMode.STOPPED -> LocationRequestSpec(
            mode = mode,
            highAccuracy = false,
            intervalMillis = config.stoppedIntervalSeconds.coerceAtLeast(1) * 1000L,
            minDistanceMeters = 0f,
        )
    }

    /** @return true si cambió el modo (hay que volver a pedir actualizaciones). */
    fun onPoint(point: LocationPoint): Boolean {
        val now = point.recordedAt.toEpochMilli()
        val current = point.geoPoint
        val fast = (point.speedKmh ?: 0.0) >= MOVING_SPEED_KMH
        val displaced = anchor?.let { GeoDistance.meters(it, current) > MOVING_DISPLACEMENT_METERS } ?: false
        if (anchor == null || fast || displaced) {
            anchor = current
        }
        if (fast || displaced) {
            lastMovementMillis = now
            return setMode(TrackingMode.MOVING)
        }
        return onTick(now)
    }

    /** @return true si cambió el modo. */
    fun onTick(nowMillis: Long): Boolean {
        if (mode == TrackingMode.MOVING && nowMillis - lastMovementMillis > STOPPED_AFTER_MILLIS) {
            return setMode(TrackingMode.STOPPED)
        }
        return false
    }

    private fun setMode(newMode: TrackingMode): Boolean {
        val changed = newMode != mode
        mode = newMode
        return changed
    }

    companion object {
        const val MOVING_SPEED_KMH = 3.0
        const val MOVING_DISPLACEMENT_METERS = 50.0
        const val STOPPED_AFTER_MILLIS = 2 * 60 * 1000L
        const val MOVING_MIN_DISTANCE_METERS = 10f
    }
}
