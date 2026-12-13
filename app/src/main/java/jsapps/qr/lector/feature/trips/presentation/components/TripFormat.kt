package jsapps.qr.lector.feature.trips.presentation.components

import jsapps.qr.lector.core.common.ServerTime
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Formatos de la app: español de México y hora de 24 h (APP-OPERADOR-NATIVA.md §11). */
object TripFormat {

    private val locale: Locale = Locale.forLanguageTag("es-MX")
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", locale)
    private val longDateFormatter = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", locale)
    private val dayMonthFormatter = DateTimeFormatter.ofPattern("d 'de' MMMM", locale)
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", locale)

    fun time(value: ZonedDateTime?): String? = value?.format(timeFormatter)

    fun time(value: LocalTime?): String? = value?.format(timeFormatter)

    /** Hora de un instante (p. ej. la descarga de la caché) en la zona de la empresa. */
    fun time(value: Instant): String = value.atZone(ServerTime.ZONE).format(timeFormatter)

    fun schedule(start: ZonedDateTime?, end: ZonedDateTime?): String? {
        val from = time(start)
        val to = time(end)
        return when {
            from != null && to != null -> "$from – $to"
            else -> from ?: to
        }
    }

    fun longDate(date: LocalDate): String = date.format(longDateFormatter).replaceFirstChar { it.titlecase(locale) }

    fun dayMonth(date: LocalDate): String = date.format(dayMonthFormatter)

    fun shortDate(date: LocalDate): String = date.format(shortDateFormatter).removeSuffix(".")

    fun km(value: Double): String = String.format(locale, "%.1f", value)

    /** Un solo nombre para la unidad: el número económico y, si no viene, las placas. */
    fun unit(unitName: String?, plates: String?): String? =
        unitName?.takeIf { it.isNotBlank() } ?: plates?.takeIf { it.isNotBlank() }

    /** El DatePicker de Material 3 trabaja con medianoche UTC. */
    fun toPickerMillis(date: LocalDate): Long = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    fun fromPickerMillis(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
}
