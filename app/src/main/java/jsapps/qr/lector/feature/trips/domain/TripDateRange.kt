package jsapps.qr.lector.feature.trips.domain

import java.time.LocalDate

/** Fechas que se pueden consultar en "Mis viajes": de 7 días atrás a 7 adelante (DECISIONES.md). */
data class TripDateRange(val today: LocalDate) {

    val yesterday: LocalDate get() = today.minusDays(1)
    val tomorrow: LocalDate get() = today.plusDays(1)
    val first: LocalDate get() = today.minusDays(DAYS_BACK)
    val last: LocalDate get() = today.plusDays(DAYS_AHEAD)

    operator fun contains(date: LocalDate): Boolean = !date.isBefore(first) && !date.isAfter(last)

    fun clamp(date: LocalDate): LocalDate = when {
        date.isBefore(first) -> first
        date.isAfter(last) -> last
        else -> date
    }

    companion object {
        const val DAYS_BACK = 7L
        const val DAYS_AHEAD = 7L

        /** Margen de la caché: un día más de cada lado para no borrar lo que se ve al cruzar la medianoche. */
        const val CACHE_MARGIN_DAYS = 1L
    }
}
