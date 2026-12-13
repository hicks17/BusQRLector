package jsapps.qr.lector.feature.trips.presentation.detail

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.PersonRemoveAlt1
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jsapps.qr.lector.R
import jsapps.qr.lector.core.ui.openInGoogleMaps
import jsapps.qr.lector.feature.location.domain.GpsIndicator
import jsapps.qr.lector.feature.location.presentation.status.GpsStatusOverlay
import jsapps.qr.lector.feature.location.presentation.status.GpsStatusViewModel
import jsapps.qr.lector.feature.location.presentation.status.rememberGpsActionHandler
import jsapps.qr.lector.feature.trips.domain.GoogleMapsRoute
import jsapps.qr.lector.feature.trips.domain.MainAction
import jsapps.qr.lector.feature.trips.domain.Trip
import jsapps.qr.lector.feature.trips.domain.TripStop
import jsapps.qr.lector.feature.trips.domain.TripSummary
import jsapps.qr.lector.feature.trips.presentation.components.PendingSyncNote
import jsapps.qr.lector.feature.trips.presentation.components.StaleDataBanner
import jsapps.qr.lector.feature.trips.presentation.components.TripFormat
import jsapps.qr.lector.feature.trips.presentation.components.TripStatusChip
import jsapps.qr.lector.presentation.components.ActionLoadingDialog
import jsapps.qr.lector.presentation.components.AnimatedPresence
import jsapps.qr.lector.presentation.components.AnimatedSection
import jsapps.qr.lector.presentation.components.ErrorDialog
import jsapps.qr.lector.presentation.components.MapStop
import jsapps.qr.lector.presentation.components.RouteMapView
import jsapps.qr.lector.presentation.components.SuccessDialog
import jsapps.qr.lector.presentation.screens.scanner.ScanViewModel
import jsapps.qr.lector.presentation.screens.scanner.ScannerCameraScreen
import jsapps.qr.lector.presentation.theme.extendedColors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceDetail(
    serviceDetailVM: ServiceDetailVM,
    gpsStatusViewModel: GpsStatusViewModel,
    onBack: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenNote: () -> Unit = {},
    onOpenIncident: () -> Unit = {},
    @StringRes feedback: Int? = null,
    onFeedbackShown: () -> Unit = {},
) {
    val state by serviceDetailVM.uiState.collectAsStateWithLifecycle()
    val gpsIndicator by gpsStatusViewModel.indicator.collectAsStateWithLifecycle()
    var activeEvent by remember { mutableStateOf<ServicesUiEvent?>(null) }

    LaunchedEffect(serviceDetailVM) {
        serviceDetailVM.events.collect { event -> activeEvent = event }
    }

    ServiceDetailContent(
        tripId = serviceDetailVM.tripId,
        state = state,
        actions = serviceDetailVM,
        onBack = onBack,
        gpsIndicator = gpsIndicator,
        onGpsAction = rememberGpsActionHandler(gpsStatusViewModel, onOpenPermissions),
        legacyEvent = activeEvent,
        onLegacyEventShown = { activeEvent = null },
        onOpenPermissions = onOpenPermissions,
        onOpenNote = onOpenNote,
        onOpenIncident = onOpenIncident,
        feedback = feedback,
        onFeedbackShown = onFeedbackShown,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceDetailContent(
    tripId: Long,
    state: ServiceDetailScreenState,
    actions: ServiceDetailActions,
    onBack: () -> Unit,
    gpsIndicator: GpsIndicator = GpsIndicator.Paused,
    onGpsAction: (GpsIndicator.Reason) -> Unit = {},
    legacyEvent: ServicesUiEvent? = null,
    onLegacyEventShown: () -> Unit = {},
    onOpenPermissions: () -> Unit = {},
    onOpenNote: () -> Unit = {},
    onOpenIncident: () -> Unit = {},
    @StringRes feedback: Int? = null,
    onFeedbackShown: () -> Unit = {},
) {
    var isScanning by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val feedbackText = feedback?.let { stringResource(it) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mapsUnavailable = stringResource(R.string.trip_google_maps_unavailable)
    var showRouteOrigin by rememberSaveable { mutableStateOf(false) }

    // Aviso del siguiente paso: 6 s con su X para cerrarlo antes. Se marca como visto al terminar; si la pantalla se va
    // antes (p. ej. al asistente de permisos), se vuelve a mostrar al regresar.
    val nextStepText = state.nextStep?.asString()
    LaunchedEffect(nextStepText) {
        if (nextStepText != null) {
            snackbarHostState.showTimed(nextStepText, NEXT_STEP_MILLIS)
            actions.onNextStepShown()
        }
    }

    // Si la bandera se apaga con el escáner abierto, no debe reaparecer solo al encenderla.
    LaunchedEffect(state.passengerQrEnabled) {
        if (!state.passengerQrEnabled) isScanning = false
    }

    LaunchedEffect(feedbackText) {
        if (feedbackText != null) {
            onFeedbackShown()
            snackbarHostState.showSnackbar(feedbackText)
        }
    }

    LaunchedEffect(state.openPermissionsRequested) {
        if (state.openPermissionsRequested) {
            actions.onPermissionsRequestHandled()
            onOpenPermissions()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.trip_detail_title, tripId)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                        }
                    },
                    actions = {
                        IconButton(onClick = actions::refresh, enabled = !state.isRefreshing) {
                            Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.action_refresh))
                        }
                    },
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                // Al terminar el viaje la barra se desliza hacia abajo en lugar de desaparecer de golpe.
                AnimatedPresence(state.tripActions?.takeIf { it.main != MainAction.None || it.canFinishEarly }) { tripActions ->
                    TripActionBar(
                        tripActions = tripActions,
                        isSubmitting = state.isSubmitting,
                        onMainAction = actions::onMainAction,
                        onEarlyFinish = actions::onEarlyFinish,
                    )
                }
            },
        ) { innerPadding ->
            // La tarjeta del GPS flota arriba y el contenido pasa por debajo al desplazarse.
            GpsStatusOverlay(
                indicator = gpsIndicator,
                onAction = onGpsAction,
                modifier = Modifier.padding(innerPadding),
            ) { cardHeight ->
                val pullState = rememberPullToRefreshState()
                PullToRefreshBox(
                    isRefreshing = state.showPullIndicator,
                    onRefresh = actions::refresh,
                    state = pullState,
                    modifier = Modifier.fillMaxSize(),
                    indicator = {
                        PullToRefreshDefaults.Indicator(
                            state = pullState,
                            isRefreshing = state.showPullIndicator,
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = cardHeight),
                        )
                    },
                ) {
                    val trip = state.trip
                    when {
                        trip != null -> TripDetailContent(
                            trip = trip,
                            state = state,
                            actions = actions,
                            topInset = cardHeight,
                            openScanner = { isScanning = true },
                            onOpenNote = onOpenNote,
                            onOpenIncident = onOpenIncident,
                            onOpenRoute = { showRouteOrigin = true },
                        )
                        state.notFound -> NotFoundView()
                        else -> LoadingView()
                    }
                }
            }
        }

        val routeTrip = state.trip
        if (showRouteOrigin && routeTrip != null && routeTrip.stops.isNotEmpty()) {
            RouteOriginSheet(
                stops = routeTrip.stops,
                onPick = { origin ->
                    val route = GoogleMapsRoute.of(routeTrip.stops, origin)
                    if (route == null || !context.openInGoogleMaps(route.url)) {
                        scope.launch { snackbarHostState.showSnackbar(mapsUnavailable) }
                    }
                },
                onDismiss = { showRouteOrigin = false },
            )
        }

        if (isScanning && state.trip != null && state.passengerQrEnabled) {
            val scanViewModel = hiltViewModel<ScanViewModel>()
            ScannerCameraScreen(
                viewModel = scanViewModel,
                serviceId = tripId.toInt(),
                onPassengerRegistered = actions::updatePassengersCount,
                onBack = { isScanning = false },
            )
        }
    }

    state.finishForm?.let { form ->
        FinishTripDialog(
            form = form,
            onPassengersChange = actions::onFinishPassengersChange,
            onKmChange = actions::onFinishKmChange,
            onUseGpsKm = actions::onUseGpsKm,
            onSubmit = actions::onSubmitFinish,
            onDismiss = actions::onDismissFinish,
        )
    }

    if (state.showEarlyFinishWarning) {
        EarlyFinishDialog(onConfirm = actions::onConfirmEarlyFinish, onDismiss = actions::onDismissEarlyFinish)
    }

    state.actionError?.let { error ->
        ErrorDialog(
            title = stringResource(R.string.error_dialog_title),
            message = error.asString(),
            onDismiss = actions::onDismissActionError,
            confirmButtonText = stringResource(R.string.action_understood),
        )
    }

    state.actionLoadingMessage?.let { ActionLoadingDialog(text = it.asString()) }

    when (legacyEvent) {
        is ServicesUiEvent.ShowError -> ErrorDialog(
            title = stringResource(R.string.passengers_error_title),
            message = legacyEvent.message.asString(),
            onDismiss = onLegacyEventShown,
            confirmButtonText = stringResource(R.string.action_understood),
        )
        is ServicesUiEvent.ShowSuccess -> SuccessDialog(
            title = stringResource(R.string.passengers_success_title),
            message = legacyEvent.message.asString(),
            onDismiss = onLegacyEventShown,
            confirmButtonText = null,
            autoDismissMillis = 1500,
        )
        null -> Unit
    }
}

@Composable
private fun TripDetailContent(
    trip: Trip,
    state: ServiceDetailScreenState,
    actions: ServiceDetailActions,
    topInset: Dp,
    openScanner: () -> Unit,
    onOpenNote: () -> Unit,
    onOpenIncident: () -> Unit,
    onOpenRoute: () -> Unit,
) {
    // Sin spacedBy: cada bloque trae su espacio arriba, así los que entran y salen con el estatus no hacen saltar el hueco.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 6.dp + topInset, end = 16.dp, bottom = 16.dp),
    ) {
        TripDetailsAccordion(trip = trip, isToday = trip.date == state.today)

        AnimatedSection(visible = trip.pendingActions > 0, topSpacing = SectionGap) { PendingSyncNote() }

        state.rejectedActions.forEach { rejected ->
            key(rejected.id) {
                Box(modifier = Modifier.padding(top = SectionGap)) {
                    RejectedActionCard(action = rejected, trip = trip, onDismiss = { actions.onDismissRejection(rejected.id) })
                }
            }
        }

        AnimatedSection(visible = trip.unconfirmed, topSpacing = SectionGap) { UnconfirmedCard() }

        AnimatedPresence(state.refreshError, topSpacing = SectionGap) { StaleDataBanner(error = it, fetchedAt = trip.fetchedAt) }

        AnimatedPresence(state.summary, topSpacing = SectionGap) { TripSummaryCard(summary = it, trip = trip) }

        if (trip.route.isNotEmpty() || trip.stops.isNotEmpty()) {
            Spacer(modifier = Modifier.height(SectionGap))
            val mapStops = remember(trip.stops) {
                trip.stops.map { MapStop(order = it.order, location = it.location, registered = it.isRegistered) }
            }
            val mapDescription = stringResource(R.string.trip_map_description, trip.stops.size)
            RouteMapView(
                route = trip.route,
                stops = mapStops,
                currentPosition = state.currentPosition,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .semantics { contentDescription = mapDescription },
            )
        }

        Spacer(modifier = Modifier.height(SectionGap))
        TripToolsRow(
            hasStops = trip.stops.isNotEmpty(),
            onOpenRoute = onOpenRoute,
            onOpenNote = onOpenNote,
            onOpenIncident = onOpenIncident,
        )

        AnimatedSection(visible = state.showPassengers, topSpacing = SectionGap) {
            PassengersSection(
                count = state.boardedPassengers,
                openScanner = openScanner,
                onAddPassenger = actions::addPassengerWithoutQr,
                onRemovePassenger = actions::removePassenger,
            )
        }

        Spacer(modifier = Modifier.height(SectionGap))
        StopsSection(trip = trip)
    }
}

private val SectionGap = 16.dp
private const val NEXT_STEP_MILLIS = 6_000L

/**
 * Datos del servicio (estatus, ruta, cliente, horario, unidad) plegados por defecto: lo que manda en esta pantalla es la
 * operación (mapa, paradas, pasajeros). Se abre y cierra con una animación.
 */
@Composable
private fun TripDetailsAccordion(trip: Trip, isToday: Boolean) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val rotation by animateFloatAsState(targetValue = if (expanded) 180f else 0f, label = "chevron")
    val stateText = stringResource(if (expanded) R.string.trip_details_expanded else R.string.trip_details_collapsed)
    OutlinedCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(if (expanded) R.string.trip_details_hide else R.string.trip_details_show),
                ) { expanded = !expanded }
                .semantics { stateDescription = stateText }
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.trip_details_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                // Plegado, la ruta basta para saber de qué viaje se trata.
                AnimatedVisibility(visible = !expanded) {
                    Text(
                        text = trip.routeName ?: stringResource(R.string.trip_route_unnamed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.rotate(rotation))
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                TripHeader(trip = trip, isToday = isToday)
            }
        }
    }
}

/** Snackbar de [millis] con X para cerrarlo; al cumplirse el tiempo se desvanece como cualquier snackbar. */
private suspend fun SnackbarHostState.showTimed(message: String, millis: Long) = coroutineScope {
    val visuals = TimedSnackbarVisuals(message)
    val timer = launch {
        val shown = snapshotFlow { currentSnackbarData }.first { it?.visuals === visuals }
        delay(millis)
        shown?.dismiss()
    }
    try {
        showSnackbar(visuals)
    } finally {
        timer.cancel()
    }
}

private class TimedSnackbarVisuals(override val message: String) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction: Boolean = true
    override val duration: SnackbarDuration = SnackbarDuration.Indefinite
}

/**
 * "Ver ruta en Google Maps" ocupa lo que sobra de la fila; nota e incidencia van como íconos. Notas e incidencias se
 * aceptan en cualquier estatus, incluso en viajes terminados (§5.7).
 */
@Composable
private fun TripToolsRow(
    hasStops: Boolean,
    onOpenRoute: () -> Unit,
    onOpenNote: () -> Unit,
    onOpenIncident: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hasStops) {
                FilledTonalButton(
                    onClick = onOpenRoute,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.trip_open_google_maps), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            AddNoteButton(onClick = onOpenNote)
            ReportIncidentButton(onClick = onOpenIncident)
        }
    }
}

@Composable
private fun TripHeader(trip: Trip, isToday: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = trip.routeName ?: stringResource(R.string.trip_route_unnamed),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        listOfNotNull(trip.clientName, trip.type).joinToString(" · ").takeIf { it.isNotBlank() }?.let {
            Text(text = it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TripStatusChip(status = trip.status, label = trip.statusName)
            if (!isToday) {
                Text(
                    text = TripFormat.longDate(trip.date),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            HeaderRow(
                icon = Icons.Default.AccessTime,
                text = TripFormat.schedule(trip.scheduledStart, trip.scheduledEnd)
                    ?: stringResource(R.string.trip_no_schedule),
            )
            Spacer(modifier = Modifier.weight(1f))
            TripFormat.unit(trip.unitName, trip.plates)?.let { HeaderRow(icon = Icons.Default.DirectionsBus, text = it) }
        }
    }
}

@Composable
private fun HeaderRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            // Horario y unidad comparten fila: si no caben, la unidad se corta en lugar de empujar el horario.
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun UnconfirmedCard() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(16.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.Top) {
            Icon(Icons.Default.Warning, contentDescription = null)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(stringResource(R.string.trip_unconfirmed), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.trip_unconfirmed_body), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun TripSummaryCard(summary: TripSummary, trip: Trip) {
    val none = stringResource(R.string.summary_no_value)
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.summary_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            SummaryRow(
                icon = Icons.Default.Groups,
                label = stringResource(R.string.summary_passengers),
                value = summary.reportedPassengers?.toString() ?: none,
            )
            SummaryRow(
                icon = Icons.Default.LocationOn,
                label = stringResource(R.string.summary_stops),
                value = stringResource(R.string.summary_stops_value, summary.registeredStops, summary.totalStops),
            )
            SummaryRow(
                icon = Icons.Default.Route,
                label = stringResource(R.string.summary_km),
                value = summary.km?.let { km ->
                    val formatted = TripFormat.km(km)
                    when (summary.kmSource) {
                        TripSummary.KmSource.GPS_ESTIMATE -> stringResource(R.string.summary_km_estimated, formatted)
                        TripSummary.KmSource.PLANNED -> stringResource(R.string.summary_km_planned, formatted)
                        else -> stringResource(R.string.summary_km_reported, formatted)
                    }
                } ?: none,
            )
            SummaryRow(
                icon = Icons.Default.AccessTime,
                label = stringResource(R.string.summary_times),
                value = TripFormat.schedule(trip.routeStartedAt, trip.finishedAt) ?: none,
            )
        }
    }
}

@Composable
private fun SummaryRow(icon: ImageVector, label: String, value: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(start = 10.dp)
                .weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun StopsSection(trip: Trip) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.trip_stops_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            if (trip.stops.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.trip_stops_progress, trip.registeredStops, trip.stops.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trip.stops.isEmpty()) {
            Text(
                text = stringResource(R.string.trip_no_stops),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        } else {
            trip.stops.forEachIndexed { index, stop ->
                if (index > 0) HorizontalDivider()
                StopRow(stop = stop)
            }
        }
    }
}

@Composable
private fun StopRow(stop: TripStop) {
    val success = MaterialTheme.extendedColors
    // Una parada se lee completa: número, estado, nombre, referencia y horas.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.Top,
    ) {
        StopNumber(order = stop.order, registered = stop.isRegistered)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stop.name ?: stringResource(R.string.stop_unnamed, stop.order),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
            stop.reference?.takeIf { it.isNotBlank() }?.let {
                Text(text = it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TripFormat.time(stop.estimatedTime)?.let {
                    Text(
                        text = stringResource(R.string.stop_estimated, it),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TripFormat.time(stop.arrivedAt)?.let {
                    Text(
                        text = stringResource(R.string.stop_arrived, it),
                        style = MaterialTheme.typography.labelLarge,
                        color = success.success,
                    )
                }
            }
        }
    }
}

/** Número de parada: verde al registrarse, con una transición de color en lugar de un cambio de golpe. */
@Composable
internal fun StopNumber(order: Int, registered: Boolean) {
    val colors = MaterialTheme.extendedColors
    val container by animateColorAsState(
        targetValue = if (registered) colors.success else MaterialTheme.colorScheme.surfaceContainerHighest,
        label = "stopContainer",
    )
    val content by animateColorAsState(
        targetValue = if (registered) colors.onSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "stopContent",
    )
    val description = stringResource(if (registered) R.string.stop_registered else R.string.stop_pending)
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(container)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(text = order.toString(), color = content, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PassengersSection(
    count: Int,
    openScanner: () -> Unit,
    onAddPassenger: () -> Unit,
    onRemovePassenger: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(
                onClick = openScanner,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                ),
            ) {
                Icon(imageVector = Icons.Default.QrCodeScanner, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.passengers_scan_qr))
            }
            OutlinedButton(onClick = onAddPassenger) {
                Icon(imageVector = Icons.Filled.PersonAddAlt1, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.passengers_manual))
            }
            PassengersBoardedCard(count = count)
        }
        if (count >= 1) {
            OutlinedButton(
                onClick = onRemovePassenger,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Icon(imageVector = Icons.Filled.PersonRemoveAlt1, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.passengers_descend))
            }

        }
    }
}

@Composable
private fun PassengersBoardedCard(count: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .padding(end = 8.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(Color.Transparent)
            ,
    ) {
        Icon(imageVector = Icons.Default.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
       /* Text(
            text = stringResource(R.string.passengers_on_board),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier
                .padding(start = 8.dp)
                .weight(1f),
        )*/

        Text(
            text = count.toString(),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@Composable
private fun LoadingView() {
    CenteredScrollable {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        Text(text = stringResource(R.string.trip_loading), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun NotFoundView() {
    CenteredScrollable {
        Icon(
            Icons.Outlined.EventBusy,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.trip_not_found_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.trip_not_found_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Contenido desplazable para que el gesto de recargar también funcione en carga y "no encontrado". */
@Composable
private fun CenteredScrollable(content: @Composable () -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
            content()
        }
    }
}
