package jsapps.qr.lector.presentation.screens.home

data class HomeUiState (
    val userName: String? = null,
    val vehicleUnit: String? = null,
    val companyName: String? = null,
    val companyUrl: String? = null,
    val userAvatarUrl: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)
