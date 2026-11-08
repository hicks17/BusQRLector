package jsapps.qr.lector.presentation.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.domain.usecases.session.GetDriverDataUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getDriverDataUseCase: GetDriverDataUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadDriverData()
    }

    fun loadDriverData() {
        getDriverDataUseCase()
            .onEach { resource ->
                _uiState.update { state ->
                    when (resource) {
                        is Resource.Loading -> state.copy(isLoading = true, error = null)
                        is Resource.Success -> state.copy(
                            isLoading = false,
                            userName = resource.data.name,
                            vehicleUnit = resource.data.unitId?.let { "U-$it" },
                            companyName = resource.data.clientName,
                            companyUrl = resource.data.companyUrl,
                            userAvatarUrl = resource.data.avatarUrl
                        )
                        is Resource.Error -> state.copy(isLoading = false, error = resource.message)
                    }
                }
            }
            .launchIn(viewModelScope)
    }
}
