package jsapps.qr.lector.feature.trips.presentation.note

import jsapps.qr.lector.core.ui.UiText
import jsapps.qr.lector.feature.trips.domain.TripCommand

data class NoteFormState(
    val text: String = "",
    val isSubmitting: Boolean = false,
    val error: UiText? = null,
) {
    val length: Int get() = text.length
    val maxLength: Int get() = TripCommand.NOTE_LENGTH.last

    /** El servidor recorta espacios: una nota de puros espacios es una nota vacía. */
    val canSubmit: Boolean get() = !isSubmitting && text.trim().length in TripCommand.NOTE_LENGTH

    companion object {
        /** Lo que se escribe más allá del límite no entra al campo, en lugar de dejar escribir y rechazar después. */
        fun clamp(value: String): String = value.take(TripCommand.NOTE_LENGTH.last)
    }
}
