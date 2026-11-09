package jsapps.qr.lector.feature.trips.presentation.detail

import jsapps.qr.lector.feature.trips.domain.TripCommand

/** Formulario de Finalizar (APP-OPERADOR-NATIVA.md §4.4, rango de pasajeros según el servidor: 0–500). */
data class FinishFormState(
    val passengers: String = "",
    val km: String = "",
    /** Paradas sin registrar al abrir el formulario (Finalizar anticipado). */
    val pendingStops: Int = 0,
    /** Km medidos por GPS desde Iniciar recorrido, como sugerencia (§4.4). */
    val gpsKm: Double? = null,
) {
    /** Sugerencia con punto decimal y un decimal, lista para el campo. */
    val gpsKmSuggestion: String? get() = gpsKm?.takeIf { it in TripCommand.KM_RANGE }?.let { String.format(java.util.Locale.US, "%.1f", it) }

    val passengersValue: Int? get() = passengers.toIntOrNull()?.takeIf { it in TripCommand.PASSENGERS_RANGE }

    /** Acepta coma o punto decimal. */
    val kmValue: Double? get() = km.trim().replace(',', '.').takeIf { it.isNotEmpty() }?.toDoubleOrNull()

    val showPassengersError: Boolean get() = passengers.isNotEmpty() && passengersValue == null

    val showKmError: Boolean get() = km.isNotBlank() && kmValue?.let { it in TripCommand.KM_RANGE } != true

    val canSubmit: Boolean get() = passengersValue != null && !showKmError

    fun toCommand(): TripCommand.Finish? {
        val passengers = passengersValue ?: return null
        if (showKmError) return null
        return TripCommand.Finish(passengers = passengers, km = kmValue)
    }

    companion object {
        const val MAX_PASSENGERS_DIGITS = 3
        const val MAX_KM_CHARS = 7

        fun sanitizePassengers(input: String): String = input.filter(Char::isDigit).take(MAX_PASSENGERS_DIGITS)

        /** Dígitos y un solo separador decimal. */
        fun sanitizeKm(input: String): String {
            val builder = StringBuilder()
            var separatorSeen = false
            for (char in input) {
                when {
                    char.isDigit() -> builder.append(char)
                    (char == '.' || char == ',') && !separatorSeen -> {
                        separatorSeen = true
                        builder.append(char)
                    }
                }
            }
            return builder.toString().take(MAX_KM_CHARS)
        }
    }
}
