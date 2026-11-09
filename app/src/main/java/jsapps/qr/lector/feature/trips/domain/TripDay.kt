package jsapps.qr.lector.feature.trips.domain

import java.time.Instant
import java.time.LocalDate

/** Lo que hay en caché para una fecha. [fetchedAt] null = nunca se ha descargado. */
data class TripDay(
    val date: LocalDate,
    val trips: List<Trip>,
    val fetchedAt: Instant?,
)
