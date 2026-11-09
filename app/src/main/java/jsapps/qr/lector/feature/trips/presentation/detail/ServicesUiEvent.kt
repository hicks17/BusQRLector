package jsapps.qr.lector.feature.trips.presentation.detail

import jsapps.qr.lector.core.ui.UiText

/** Avisos de una sola vez de la sección heredada de pasajeros a bordo. */
sealed class ServicesUiEvent {
    data class ShowSuccess(val message: UiText) : ServicesUiEvent()
    data class ShowError(val message: UiText) : ServicesUiEvent()
}
