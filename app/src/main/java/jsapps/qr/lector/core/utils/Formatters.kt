package jsapps.qr.lector.core.utils


import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

fun formatLocalDateToSpanish(date: LocalDate): String {
    // Definimos el patrón: "d 'de' MMMM" resulta en "25 de julio"
    val formatter = DateTimeFormatter.ofPattern(
        "d 'de' MMMM",
        Locale.forLanguageTag("es-ES") // ✅ Forma moderna y recomendada
    )
    return date.format(formatter)
}