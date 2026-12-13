package jsapps.qr.lector.core.common

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * El servidor devuelve fechas en hora local de la empresa SIN zona (`2026-11-04T07:15:00`); hoy todas las
 * empresas y la sesión de PostgreSQL usan America/Mexico_City (ver DECISIONES.md). Solo `hora_servidor` y
 * `ultima_fecha` vienen en UTC con `Z`.
 */
object ServerTime {

    val ZONE: ZoneId = ZoneId.of("America/Mexico_City")

    /** "Hoy" de la empresa, que es el que usa `GET /app/viajes` cuando no se manda `fecha`. */
    fun today(clock: Clock): LocalDate = LocalDate.now(clock.withZone(ZONE))

    fun parseLocal(value: String?): ZonedDateTime? {
        if (value.isNullOrBlank()) return null
        return try {
            LocalDateTime.parse(value, DateTimeFormatter.ISO_LOCAL_DATE_TIME).atZone(ZONE)
        } catch (_: DateTimeParseException) {
            parseInstant(value)?.atZone(ZONE)
        }
    }

    fun parseInstant(value: String?): Instant? {
        if (value.isNullOrBlank()) return null
        return try {
            OffsetDateTime.parse(value, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toInstant()
        } catch (_: DateTimeParseException) {
            null
        }
    }

    /** Hora local de la empresa sin zona, el mismo formato que devuelve el servidor (`2026-11-04T07:15:00`). */
    fun formatLocal(instant: Instant): String =
        instant.atZone(ZONE).toLocalDateTime().truncatedTo(java.time.temporal.ChronoUnit.SECONDS)
            .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)

    /** Formato que manda la app: ISO 8601 con la zona del momento del evento, p. ej. `2026-11-04T07:15:00-06:00`. */
    fun format(instant: Instant): String =
        instant.atZone(ZONE).truncatedTo(java.time.temporal.ChronoUnit.SECONDS)
            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
}
