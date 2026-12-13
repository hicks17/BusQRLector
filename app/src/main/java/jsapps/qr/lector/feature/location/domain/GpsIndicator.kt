package jsapps.qr.lector.feature.location.domain

import jsapps.qr.lector.core.device.DeviceStatus

/** Barra fija del GPS (APP-OPERADOR-NATIVA.md §4.9). */
sealed interface GpsIndicator {
    /** Verde: "Enviando ubicación". */
    data object Sending : GpsIndicator

    /** Amarillo: "Sin red — N puntos en cola". */
    data class Queued(val points: Int) : GpsIndicator

    /** Rojo, con botón al ajuste correspondiente. */
    data class Problem(val reason: Reason) : GpsIndicator

    /** Gris: "Ubicación en pausa (sin viaje activo)". */
    data object Paused : GpsIndicator

    enum class Reason {
        LOCATION_PERMISSION,
        GPS_OFF,
        BACKGROUND_PERMISSION,
        NOTIFICATIONS,
        BATTERY_OPTIMIZATION,

        /**
         * No está en la tabla de §4.9: "Revisa la fecha y hora del teléfono" (§7). Con el reloj adelantado más de 2 min el
         * servidor descarta los puntos.
         */
        CLOCK_SKEW,

        /** No está en la tabla de §4.9: hay viaje iniciado pero el servicio no corre (no se pudo iniciar o lo mataron). */
        SERVICE_STOPPED,
    }
}

object GpsIndicatorResolver {

    /** Los problemas se muestran aunque no haya viaje: así se corrigen antes de salir. */
    fun resolve(
        device: DeviceStatus,
        hasActiveTrip: Boolean,
        tracking: TrackingStatus,
        online: Boolean,
        queuedPoints: Int,
        clockSkewed: Boolean = false,
    ): GpsIndicator {
        val problem = when {
            // Con ubicación aproximada (≈ 2 km) el servidor descarta todos los puntos por precisión.
            !device.fineLocation -> GpsIndicator.Reason.LOCATION_PERMISSION
            !device.locationEnabled -> GpsIndicator.Reason.GPS_OFF
            clockSkewed -> GpsIndicator.Reason.CLOCK_SKEW
            !device.backgroundLocation -> GpsIndicator.Reason.BACKGROUND_PERMISSION
            !device.notificationsEnabled -> GpsIndicator.Reason.NOTIFICATIONS
            !device.ignoringBatteryOptimizations -> GpsIndicator.Reason.BATTERY_OPTIMIZATION
            hasActiveTrip && !tracking.serviceRunning -> GpsIndicator.Reason.SERVICE_STOPPED
            else -> null
        }
        return when {
            problem != null -> GpsIndicator.Problem(problem)
            !hasActiveTrip -> GpsIndicator.Paused
            !online || tracking.lastUploadFailed -> GpsIndicator.Queued(queuedPoints)
            else -> GpsIndicator.Sending
        }
    }
}
