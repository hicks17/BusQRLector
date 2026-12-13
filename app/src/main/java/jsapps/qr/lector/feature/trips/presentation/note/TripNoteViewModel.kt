package jsapps.qr.lector.feature.trips.presentation.note

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.ui.toUiText
import jsapps.qr.lector.feature.trips.domain.SubmitTripActionUseCase
import jsapps.qr.lector.feature.trips.domain.TripCommand
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock

/** Notas (§4.5): se encolan como cualquier acción del viaje y se envían en cuanto hay red. */
@HiltViewModel(assistedFactory = TripNoteViewModel.Factory::class)
class TripNoteViewModel @AssistedInject constructor(
    @Assisted val tripId: Long,
    private val submitTripAction: SubmitTripActionUseCase,
    private val clock: Clock,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(tripId: Long): TripNoteViewModel
    }

    private val _uiState = MutableStateFlow(NoteFormState())
    val uiState: StateFlow<NoteFormState> = _uiState.asStateFlow()

    private val _sent = Channel<Unit>(Channel.BUFFERED)

    /** Una vez guardada en la cola: la pantalla se cierra. */
    val sent: Flow<Unit> = _sent.receiveAsFlow()

    fun onTextChange(value: String) {
        _uiState.update { it.copy(text = NoteFormState.clamp(value), error = null) }
    }

    fun onSubmit() {
        val state = _uiState.value
        if (!state.canSubmit) return
        val submittedAt = clock.instant()
        _uiState.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            when (val result = submitTripAction(tripId, TripCommand.AddNote(state.text), submittedAt)) {
                is AppResult.Success -> _sent.send(Unit)
                is AppResult.Failure -> _uiState.update { it.copy(isSubmitting = false, error = result.error.toUiText()) }
            }
        }
    }
}
