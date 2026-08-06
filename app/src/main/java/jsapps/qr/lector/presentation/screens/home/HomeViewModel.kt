package jsapps.qr.lector.presentation.screens.home

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import jsapps.qr.lector.presentation.screens.home.HomeUiState
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor() : ViewModel() {

    val uiState = MutableStateFlow(HomeUiState())
    private val _uiState = MutableStateFlow(HomeUiState())


}