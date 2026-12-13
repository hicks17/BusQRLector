package jsapps.qr.lector.feature.trips.presentation.detail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import jsapps.qr.lector.R
import jsapps.qr.lector.feature.trips.domain.MainAction
import jsapps.qr.lector.feature.trips.domain.PendingTripAction
import jsapps.qr.lector.feature.trips.domain.Trip
import jsapps.qr.lector.feature.trips.domain.TripActions
import jsapps.qr.lector.feature.trips.presentation.components.TripFormat
import jsapps.qr.lector.presentation.components.AnimatedPresence
import jsapps.qr.lector.presentation.theme.extendedColors

/** Botón principal único, grande y abajo (§4.3), con el acceso secundario "Finalizar" si quedan paradas. */
@Composable
internal fun TripActionBar(
    tripActions: TripActions,
    isSubmitting: Boolean,
    onMainAction: () -> Unit,
    onEarlyFinish: () -> Unit,
) {
    val main = tripActions.main
    if (main == MainAction.None && !tripActions.canFinishEarly) return
    Surface(tonalElevation = 3.dp, shadowElevation = 3.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Cada cambio de estatus cambia la barra: los textos se cruzan y los botones entran o salen deslizando.
            AnimatedPresence((main as? MainAction.ArriveAtStop)?.stop) { stop ->
                AnimatedContent(targetState = stop, contentKey = { it.id }, label = "nextStop") { shown ->
                    val name = shown.name ?: stringResource(R.string.stop_unnamed, shown.order)
                    Text(
                        text = TripFormat.time(shown.estimatedTime)
                            ?.let { stringResource(R.string.next_stop_with_eta, name, it) }
                            ?: stringResource(R.string.next_stop, name),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier.animateContentSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedVisibility(
                    visible = tripActions.canFinishEarly,
                    enter = expandHorizontally() + fadeIn(),
                    exit = shrinkHorizontally() + fadeOut(),
                ) {
                    OutlinedButton(
                        onClick = onEarlyFinish,
                        enabled = !isSubmitting,
                        modifier = Modifier.heightIn(min = ACTION_HEIGHT),
                    ) {
                        Text(stringResource(R.string.action_finish))
                    }
                }
                if (main != MainAction.None) {
                    Button(
                        onClick = onMainAction,
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ACTION_HEIGHT),
                    ) {
                        AnimatedContent(
                            targetState = main.takeUnless { isSubmitting },
                            contentKey = { it?.animationKey },
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "mainAction",
                        ) { action ->
                            if (action == null) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 3.dp)
                            } else {
                                Text(text = action.label(), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

private val MainAction.animationKey: Any
    get() = when (this) {
        is MainAction.ArriveAtStop -> stop.id
        else -> this::class
    }

@Composable
private fun MainAction.label(): String = when (this) {
    MainAction.Confirm -> stringResource(R.string.action_confirm)
    MainAction.StartRoute -> stringResource(R.string.action_start_route)
    is MainAction.ArriveAtStop -> stringResource(R.string.action_arrive_stop, stop.order)
    MainAction.Finish -> stringResource(R.string.action_finish)
    MainAction.None -> ""
}

/** "Si el servidor responde 409, mostrar message y recargar el viaje" (§4.3): el aviso queda hasta que se descarta. */
@Composable
internal fun RejectedActionCard(action: PendingTripAction, trip: Trip, onDismiss: () -> Unit) {
    val title = when (action.kind) {
        PendingTripAction.Kind.CONFIRM -> stringResource(R.string.rejected_confirm)
        PendingTripAction.Kind.START_ROUTE -> stringResource(R.string.rejected_start_route)
        PendingTripAction.Kind.ARRIVE_STOP -> {
            val order = trip.stops.firstOrNull { it.id == action.stopId }?.order
            if (order != null) stringResource(R.string.rejected_stop, order) else stringResource(R.string.rejected_stop_unknown)
        }
        PendingTripAction.Kind.FINISH -> stringResource(R.string.rejected_finish)
        PendingTripAction.Kind.NOTE -> stringResource(R.string.rejected_note)
        PendingTripAction.Kind.INCIDENT -> stringResource(R.string.rejected_incident)
    }
    val message = when {
        action.errorCode == PendingTripAction.EXPIRED_CODE -> stringResource(R.string.rejected_expired)
        !action.errorMessage.isNullOrBlank() -> action.errorMessage
        else -> stringResource(R.string.rejected_default)
    }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 8.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.ErrorOutline, contentDescription = null)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    Text(message, style = MaterialTheme.typography.bodyMedium)
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.action_understood))
            }
        }
    }
}

@Composable
internal fun EarlyFinishDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Flag, contentDescription = null) },
        title = { Text(stringResource(R.string.early_finish_title)) },
        text = { Text(stringResource(R.string.early_finish_body)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.early_finish_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/** Finalizar (§4.4): pasajeros obligatorio 0–500, km opcional 0–5000. El botón del diálogo es la confirmación. */
@Composable
internal fun FinishTripDialog(
    form: FinishFormState,
    onPassengersChange: (String) -> Unit,
    onKmChange: (String) -> Unit,
    onUseGpsKm: () -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.finish_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (form.pendingStops > 0) {
                    Text(
                        text = pluralStringResource(R.plurals.finish_pending_stops, form.pendingStops, form.pendingStops),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                OutlinedTextField(
                    value = form.passengers,
                    onValueChange = onPassengersChange,
                    label = { Text(stringResource(R.string.finish_passengers)) },
                    isError = form.showPassengersError,
                    supportingText = {
                        Text(
                            stringResource(
                                if (form.showPassengersError) R.string.finish_passengers_error else R.string.finish_passengers_help
                            )
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.km,
                    onValueChange = onKmChange,
                    label = { Text(stringResource(R.string.finish_km)) },
                    isError = form.showKmError,
                    supportingText = {
                        Text(stringResource(if (form.showKmError) R.string.finish_km_error else R.string.finish_km_help))
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (form.canSubmit) onSubmit() }),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                form.gpsKmSuggestion?.let { suggestion ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.finish_km_gps_suggestion, suggestion),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onUseGpsKm, enabled = form.km != suggestion) {
                            Text(stringResource(R.string.finish_km_use_gps))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onSubmit, enabled = form.canSubmit) { Text(stringResource(R.string.finish_confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

private val ACTION_HEIGHT = 56.dp

/** Agregar nota (§4.3): disponible en cualquier estatus. Solo ícono; el nombre lo lee TalkBack. */
@Composable
internal fun AddNoteButton(onClick: () -> Unit) {
    OutlinedIconButton(onClick = onClick, modifier = Modifier.size(ACTION_ICON_SIZE)) {
        Icon(Icons.AutoMirrored.Outlined.NoteAdd, contentDescription = stringResource(R.string.trip_add_note))
    }
}

/** Reportar incidencia (§4.3): disponible en cualquier estatus, en ámbar de advertencia. */
@Composable
internal fun ReportIncidentButton(onClick: () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.extendedColors.warningContainer,
            contentColor = MaterialTheme.extendedColors.onWarningContainer,
        ),
        modifier = Modifier.size(ACTION_ICON_SIZE),
    ) {
        Icon(Icons.Outlined.WarningAmber, contentDescription = stringResource(R.string.trip_report_incident))
    }
}

private val ACTION_ICON_SIZE = 48.dp
