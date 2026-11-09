package jsapps.qr.lector.feature.trips.presentation.incident

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.ui.toUiText
import jsapps.qr.lector.feature.catalogs.domain.CatalogRepository
import jsapps.qr.lector.feature.trips.domain.EventLocationProvider
import jsapps.qr.lector.feature.trips.domain.SubmitTripActionUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock

/**
 * Incidencias (§4.6). Los catálogos salen de la caché y se recargan al abrir la pantalla (§3.4); así también se corrige
 * un CATALOGO_INVALIDO. Hora y ubicación son las del momento de tocar "Enviar".
 */
@HiltViewModel(assistedFactory = TripIncidentViewModel.Factory::class)
class TripIncidentViewModel @AssistedInject constructor(
    @Assisted val tripId: Long,
    private val catalogRepository: CatalogRepository,
    private val submitTripAction: SubmitTripActionUseCase,
    private val eventLocation: EventLocationProvider,
    private val clock: Clock,
) : ViewModel(), IncidentActions {

    @AssistedFactory
    interface Factory {
        fun create(tripId: Long): TripIncidentViewModel
    }

    private val _uiState = MutableStateFlow(IncidentFormState())
    val uiState: StateFlow<IncidentFormState> = _uiState.asStateFlow()

    private val _sent = Channel<Unit>(Channel.BUFFERED)
    val sent: Flow<Unit> = _sent.receiveAsFlow()

    init {
        viewModelScope.launch {
            catalogRepository.observeCatalogs().collect { catalogs -> _uiState.update { it.copy(catalogs = catalogs) } }
        }
        refreshCatalogs()
    }

    override fun onTypeSelected(id: Long?) = _uiState.update { it.copy(typeId = id, error = null) }

    override fun onFormalChange(formal: Boolean) = _uiState.update { it.copy(formal = formal, error = null) }

    override fun onCauseSelected(id: Long) = _uiState.update { it.copy(causeId = id, error = null) }

    override fun onEffectSelected(id: Long) = _uiState.update { it.copy(effectId = id, error = null) }

    override fun onCommentChange(value: String) =
        _uiState.update { it.copy(comment = IncidentFormState.clampComment(value), error = null) }

    override fun onRetryCatalogs() = refreshCatalogs()

    override fun onSubmit() {
        if (!_uiState.value.canSubmit) return
        val submittedAt = clock.instant()
        _uiState.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            val command = _uiState.value.toCommand(eventLocation.current())
            if (command == null) {
                _uiState.update { it.copy(isSubmitting = false) }
                return@launch
            }
            when (val result = submitTripAction(tripId, command, submittedAt)) {
                is AppResult.Success -> _sent.send(Unit)
                is AppResult.Failure -> _uiState.update { it.copy(isSubmitting = false, error = result.error.toUiText()) }
            }
        }
    }

    private fun refreshCatalogs() {
        _uiState.update { it.copy(catalogsLoading = true, catalogsError = null) }
        viewModelScope.launch {
            val result = catalogRepository.refresh()
            _uiState.update {
                it.copy(
                    catalogsLoading = false,
                    // Con caché el error de red no estorba: solo se muestra si no hay nada que elegir.
                    catalogsError = (result as? AppResult.Failure)?.error?.toUiText(),
                )
            }
        }
    }
}
