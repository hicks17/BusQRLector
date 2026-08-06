package jsapps.qr.lector.presentation.screens.scanner

sealed interface ScannerState {
    object SearchingQR : ScannerState
    object ValidatingQR : ScannerState
    data class ScanResult(val isValid: Boolean, val message: String? = null) : ScannerState
}