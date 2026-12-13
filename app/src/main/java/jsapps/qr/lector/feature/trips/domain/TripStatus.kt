package jsapps.qr.lector.feature.trips.domain

/** `estatus` del viaje. Cualquier otro valor que defina la web es [OTHER] y se trata como solo lectura. */
enum class TripStatus(val wireValue: String?) {
    SCHEDULED("programado"),
    CONFIRMED("confirmado"),
    TO_START("en_traslado"),
    IN_PROGRESS("en_curso"),
    FINISHED("terminado"),
    CANCELLED("cancelado"),
    OTHER(null);

    /** Viaje iniciado: el GPS debe estar encendido y se aceptan llegadas a parada y Finalizar. */
    val isActive: Boolean get() = this == TO_START || this == IN_PROGRESS

    companion object {
        fun fromWire(value: String?): TripStatus = entries.firstOrNull { it.wireValue != null && it.wireValue == value } ?: OTHER
    }
}
