package jsapps.qr.lector.presentation.screens.services

sealed class ServicesUiEvent {
    data class ShowSuccess(val message: String) : ServicesUiEvent()
    data class ShowError(val message: String) : ServicesUiEvent()
}