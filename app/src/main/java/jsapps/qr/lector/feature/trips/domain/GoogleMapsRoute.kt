package jsapps.qr.lector.feature.trips.domain

/** Desde dónde se abre la ruta en Google Maps. */
sealed interface RouteOrigin {
    /** Desde donde esté el teléfono hacia las paradas pendientes (todas si no hay pendientes). */
    data object CurrentLocation : RouteOrigin

    /** Desde la parada [order] y las siguientes: el operador ya está ahí o va a arrancar desde ahí. */
    data class FromStop(val order: Int) : RouteOrigin
}

/**
 * Ruta por las paradas como enlace de Google Maps (Maps URLs, `dir`). Maps admite 9 puntos intermedios: desde la ubicación
 * caben 10 paradas y desde una parada 11. Con más se abre el tramo siguiente ([isPartial]).
 */
data class GoogleMapsRoute(
    val url: String,
    val firstStop: Int,
    val lastStop: Int,
    val isPartial: Boolean,
) {
    companion object {
        const val MAX_WAYPOINTS = 9
        private const val BASE = "https://www.google.com/maps/dir/?api=1&travelmode=driving"

        fun of(stops: List<TripStop>, origin: RouteOrigin): GoogleMapsRoute? {
            val ordered = stops.sortedBy { it.order }
            return when (origin) {
                RouteOrigin.CurrentLocation -> {
                    val pending = ordered.filterNot { it.isRegistered }.ifEmpty { ordered }
                    build(origin = null, targets = pending.take(MAX_WAYPOINTS + 1), total = pending.size)
                }
                is RouteOrigin.FromStop -> {
                    val start = ordered.indexOfFirst { it.order == origin.order }
                    if (start < 0) return null
                    val rest = ordered.drop(start)
                    // Desde la última parada no hay ruta que seguir: Maps lleva a ella desde donde esté el teléfono.
                    if (rest.size == 1) {
                        build(origin = null, targets = rest, total = 1)
                    } else {
                        val shown = rest.take(MAX_WAYPOINTS + 2)
                        build(origin = shown.first(), targets = shown.drop(1), total = rest.size)
                    }
                }
            }
        }

        private fun build(origin: TripStop?, targets: List<TripStop>, total: Int): GoogleMapsRoute? {
            if (targets.isEmpty()) return null
            val url = buildString {
                append(BASE)
                origin?.let { append("&origin=").append(it.coordinates()) }
                append("&destination=").append(targets.last().coordinates())
                val middle = targets.dropLast(1)
                if (middle.isNotEmpty()) append("&waypoints=").append(middle.joinToString("%7C") { it.coordinates() })
            }
            val shown = targets.size + if (origin != null) 1 else 0
            return GoogleMapsRoute(
                url = url,
                firstStop = (origin ?: targets.first()).order,
                lastStop = targets.last().order,
                isPartial = shown < total,
            )
        }

        private fun TripStop.coordinates() = "${location.lat}%2C${location.lng}"
    }
}
