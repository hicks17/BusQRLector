package jsapps.qr.lector.feature.trips.presentation.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.SyncProblem
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jsapps.qr.lector.R
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.core.ui.toUiText
import jsapps.qr.lector.feature.trips.domain.Trip
import jsapps.qr.lector.feature.trips.domain.TripDateRange
import jsapps.qr.lector.feature.trips.presentation.components.PendingSyncNote
import jsapps.qr.lector.feature.trips.presentation.components.RejectedActionNote
import jsapps.qr.lector.feature.trips.presentation.components.StaleDataBanner
import jsapps.qr.lector.feature.trips.presentation.components.TripFormat
import jsapps.qr.lector.feature.trips.presentation.components.TripStatusChip
import java.time.LocalDate

@Composable
fun ServicesScreen(servicesVM: ServicesViewModel, goToDetail: (Long) -> Unit) {
    val state by servicesVM.uiState.collectAsStateWithLifecycle()
    ServicesContent(state = state, actions = servicesVM, onOpenTrip = goToDetail)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicesContent(
    state: ServicesScreenState,
    actions: ServicesActions,
    onOpenTrip: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        DateHeader(state = state, actions = actions)

        PullToRefreshBox(
            isRefreshing = state.showPullIndicator,
            onRefresh = actions::onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            // Todo vive en un LazyColumn para que el gesto de recargar funcione también en vacío y en error.
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                state.staleSince?.let { fetchedAt ->
                    item(key = "stale") {
                        StaleDataBanner(error = state.refreshError ?: DataError.NoConnection, fetchedAt = fetchedAt)
                    }
                }
                val blockingError = state.blockingError
                when {
                    state.isInitialLoading -> item(key = "loading") { LoadingState() }
                    blockingError != null -> item(key = "error") {
                        ErrorState(error = blockingError, onRetry = actions::onRefresh)
                    }
                    state.isEmpty -> item(key = "empty") { EmptyState() }
                    else -> items(state.trips, key = { it.id }) { trip ->
                        TripCard(trip = trip, selectedDate = state.selectedDate, onClick = { onOpenTrip(trip.id) })
                    }
                }
            }
        }
    }

    if (state.showDatePicker) {
        TripDatePickerDialog(
            selected = state.selectedDate,
            range = state.dateRange,
            onSelect = actions::onSelectDate,
            onDismiss = actions::onDismissDatePicker,
        )
    }
}

@Composable
private fun DateHeader(state: ServicesScreenState, actions: ServicesActions) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = when {
                state.isToday -> stringResource(R.string.trips_title_today)
                state.isTomorrow -> stringResource(R.string.trips_title_tomorrow)
                state.isYesterday -> stringResource(R.string.trips_title_yesterday)
                else -> stringResource(R.string.trips_title_date, TripFormat.dayMonth(state.selectedDate))
            },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = TripFormat.longDate(state.selectedDate),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = state.isYesterday,
                onClick = actions::onSelectYesterday,
                label = { Text(stringResource(R.string.trips_chip_yesterday)) },
            )
            FilterChip(
                selected = state.isToday,
                onClick = actions::onSelectToday,
                label = { Text(stringResource(R.string.trips_chip_today)) },
            )
            FilterChip(
                selected = state.isTomorrow,
                onClick = actions::onSelectTomorrow,
                label = { Text(stringResource(R.string.trips_chip_tomorrow)) },
            )
            AssistChip(
                onClick = actions::onOpenDatePicker,
                label = {
                    Text(
                        if (state.isYesterday || state.isToday || state.isTomorrow) {
                            stringResource(R.string.trips_chip_other_date)
                        } else {
                            TripFormat.shortDate(state.selectedDate)
                        }
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = stringResource(R.string.trips_pick_date),
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
        }
    }
}

@Composable
private fun TripCard(trip: Trip, selectedDate: LocalDate, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(containerColor = colors.surface),
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TripIdChip(tripId = trip.id)
                // Viaje de otro día que sigue activo (la consulta de hoy incluye los de ayer sin terminar).
                if (trip.date != selectedDate) {
                    Text(
                        text = stringResource(R.string.trip_from_date, TripFormat.shortDate(trip.date)),
                        style = typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                TripStatusChip(status = trip.status, label = trip.statusName)
            }

            Text(
                text = trip.routeName ?: stringResource(R.string.trip_route_unnamed),
                style = typography.titleLarge,
                color = colors.onSurface,
                fontWeight = FontWeight.Bold,
            )

            listOfNotNull(trip.clientName, trip.type).joinToString(" · ").takeIf { it.isNotBlank() }?.let {
                Text(text = it, style = typography.bodyMedium, color = colors.onSurfaceVariant)
            }

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                InfoRow(
                    icon = Icons.Default.AccessTime,
                    text = TripFormat.schedule(trip.scheduledStart, trip.scheduledEnd)
                        ?: stringResource(R.string.trip_no_schedule),
                )
                Spacer(modifier = Modifier.weight(1f))
                TripFormat.unit(trip.unitName, trip.plates)?.let { InfoRow(icon = Icons.Default.DirectionsBus, text = it) }
            }

            if (trip.rejectedActions > 0) RejectedActionNote()
            if (trip.pendingActions > 0) PendingSyncNote()

            if (trip.unconfirmed) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = colors.error, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.trip_unconfirmed),
                        style = typography.labelLarge,
                        color = colors.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(8.dp))
        // Si no cabe junto al horario, la unidad se corta en lugar de empujarlo.
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Número del viaje en un chip delineado; no es un control, así que no recibe toques. */
@Composable
private fun TripIdChip(tripId: Long) {
    val description = stringResource(R.string.trip_number, tripId)
    Surface(
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Text(
            text = stringResource(R.string.trip_id_chip, tripId),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun LazyItemScope.LoadingState() {
    CenteredMessage {
        CircularProgressIndicator()
        Text(stringResource(R.string.trips_loading), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun LazyItemScope.EmptyState() {
    CenteredMessage {
        Icon(
            Icons.Outlined.EventBusy,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            stringResource(R.string.trips_empty),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.trips_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LazyItemScope.ErrorState(error: DataError, onRetry: () -> Unit) {
    CenteredMessage {
        Icon(
            Icons.Outlined.SyncProblem,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.error,
        )
        Text(
            stringResource(R.string.trips_error_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            error.toUiText().asString(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Button(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
    }
}

@Composable
private fun LazyItemScope.CenteredMessage(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillParentMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TripDatePickerDialog(
    selected: LocalDate,
    range: TripDateRange,
    onSelect: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val selectableDates = remember(range) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = TripFormat.fromPickerMillis(utcTimeMillis) in range
            override fun isSelectableYear(year: Int): Boolean = year in range.first.year..range.last.year
        }
    }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = TripFormat.toPickerMillis(selected),
        yearRange = range.first.year..range.last.year,
        selectableDates = selectableDates,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { pickerState.selectedDateMillis?.let { onSelect(TripFormat.fromPickerMillis(it)) } ?: onDismiss() }
            ) { Text(stringResource(R.string.action_accept)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    ) {
        DatePicker(state = pickerState)
    }
}
