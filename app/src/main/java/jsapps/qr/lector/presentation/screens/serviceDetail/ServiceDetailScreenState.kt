package jsapps.qr.lector.presentation.screens.serviceDetail

import jsapps.qr.lector.domain.model.Service

data class ServiceDetailScreenState (
    val service: Service? = null,
    val isLoading: Boolean = false,
    val actionLoadingMessage: String? = null,
    val isScanning: Boolean = false,
    val error: String? = null
)