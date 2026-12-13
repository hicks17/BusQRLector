package jsapps.qr.lector.feature.location.presentation.status

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import jsapps.qr.lector.R
import jsapps.qr.lector.feature.location.domain.GpsIndicator
import jsapps.qr.lector.presentation.theme.extendedColors

/**
 * Tarjeta del GPS (§4.9) fija debajo de la barra superior y fuera de [content]: no se desplaza con él. Su altura se descuenta
 * de [content] en la misma medición, así que al aparecer u ocultarse el contenido baja o sube con ella y nunca se solapan.
 * Sin viaje activo y sin problemas ("en pausa") no se muestra. En [modifier] va el padding del Scaffold.
 */
@Composable
fun GpsStatusHost(
    indicator: GpsIndicator,
    onAction: (GpsIndicator.Reason) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        contents = listOf<@Composable () -> Unit>(
            { AnimatedGpsStatus(indicator = indicator, onAction = onAction) },
            content,
        ),
        modifier = modifier.fillMaxSize(),
    ) { (cardMeasurables, contentMeasurables), constraints ->
        val cards = cardMeasurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val cardHeight = cards.maxOfOrNull { it.height } ?: 0
        val contentHeight = (constraints.maxHeight - cardHeight).coerceAtLeast(0)
        val contents = contentMeasurables.map {
            it.measure(constraints.copy(minHeight = contentHeight, maxHeight = contentHeight))
        }
        layout(constraints.maxWidth, constraints.maxHeight) {
            contents.forEach { it.place(0, cardHeight) }
            cards.forEach { it.place(0, 0) }
        }
    }
}

/**
 * Tarjeta del GPS flotando arriba de [content], que ocupa todo el alto y se desplaza por debajo de ella. [content] recibe la
 * altura de la tarjeta (0 si está oculta) para dejar ese espacio al inicio y que en reposo no tape nada.
 */
@Composable
fun GpsStatusOverlay(
    indicator: GpsIndicator,
    onAction: (GpsIndicator.Reason) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (cardHeight: Dp) -> Unit,
) {
    SubcomposeLayout(modifier = modifier.fillMaxSize()) { constraints ->
        val cards = subcompose("card") { AnimatedGpsStatus(indicator = indicator, onAction = onAction) }
            .map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val cardHeight = (cards.maxOfOrNull { it.height } ?: 0).toDp()
        val contents = subcompose("content") { content(cardHeight) }.map { it.measure(constraints) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            contents.forEach { it.place(0, 0) }
            cards.forEach { it.place(0, 0) }
        }
    }
}

/** Qué hace el botón de la tarjeta según el problema. */
@Composable
fun rememberGpsActionHandler(
    viewModel: GpsStatusViewModel,
    onOpenPermissions: () -> Unit,
): (GpsIndicator.Reason) -> Unit {
    val context = LocalContext.current
    val openPermissions by rememberUpdatedState(onOpenPermissions)
    return remember(context, viewModel) {
        { reason ->
            when (reason) {
                GpsIndicator.Reason.GPS_OFF -> context.openSettings(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                GpsIndicator.Reason.CLOCK_SKEW -> context.openSettings(Settings.ACTION_DATE_SETTINGS)
                GpsIndicator.Reason.SERVICE_STOPPED -> viewModel.restartTracking()
                else -> openPermissions()
            }
        }
    }
}

private fun Context.openSettings(action: String) {
    runCatching { startActivity(Intent(action)) }
}

@Composable
private fun AnimatedGpsStatus(indicator: GpsIndicator, onAction: (GpsIndicator.Reason) -> Unit) {
    AnimatedVisibility(
        visible = indicator != GpsIndicator.Paused,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        // Mientras se oculta sigue mostrando el último estado, no "en pausa".
        var lastVisible by remember { mutableStateOf(indicator) }
        SideEffect { if (indicator != GpsIndicator.Paused) lastVisible = indicator }
        AnimatedContent(
            targetState = if (indicator != GpsIndicator.Paused) indicator else lastVisible,
            // Solo se anima el cambio de estado; que suban los puntos en cola no.
            contentKey = { it.animationKey },
            transitionSpec = {
                (fadeIn() + slideInVertically { -it / 2 }) togetherWith (fadeOut() + slideOutVertically { -it / 2 }) using
                    SizeTransform(clip = false)
            },
            label = "gpsStatus",
        ) { shown ->
            GpsStatusContent(indicator = shown, onAction = onAction)
        }
    }
}

private val GpsIndicator.animationKey: Any
    get() = when (this) {
        is GpsIndicator.Problem -> reason
        else -> this::class
    }

@Composable
fun GpsStatusContent(
    indicator: GpsIndicator,
    onAction: (GpsIndicator.Reason) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = MaterialTheme.extendedColors
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (indicator) {
        GpsIndicator.Sending -> extended.successContainer to extended.onSuccessContainer
        is GpsIndicator.Queued -> extended.warningContainer to extended.onWarningContainer
        is GpsIndicator.Problem -> colors.errorContainer to colors.onErrorContainer
        GpsIndicator.Paused -> colors.surfaceContainerHighest to colors.onSurfaceVariant
    }
    val icon: ImageVector = when (indicator) {
        GpsIndicator.Sending -> Icons.Outlined.MyLocation
        is GpsIndicator.Queued -> Icons.Outlined.CloudOff
        is GpsIndicator.Problem ->
            if (indicator.reason == GpsIndicator.Reason.CLOCK_SKEW) Icons.Outlined.Schedule else Icons.Outlined.LocationOff
        GpsIndicator.Paused -> Icons.Outlined.PauseCircle
    }
    val text = when (indicator) {
        GpsIndicator.Sending -> stringResource(R.string.gps_sending)
        is GpsIndicator.Queued -> pluralStringResource(R.plurals.gps_queued, indicator.points, indicator.points)
        is GpsIndicator.Problem -> stringResource(indicator.reason.textRes())
        GpsIndicator.Paused -> stringResource(R.string.gps_paused)
    }
    // Estilo snackbar: tarjeta redondeada con sombra, separada de los bordes de la pantalla.
    Surface(
        color = container,
        contentColor = content,
        shape = MaterialTheme.shapes.large,
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
            if (indicator is GpsIndicator.Problem) {
                TextButton(onClick = { onAction(indicator.reason) }) {
                    Text(stringResource(indicator.reason.actionRes()), color = content)
                }
            }
        }
    }
}

private fun GpsIndicator.Reason.textRes(): Int = when (this) {
    GpsIndicator.Reason.LOCATION_PERMISSION -> R.string.gps_problem_location
    GpsIndicator.Reason.GPS_OFF -> R.string.gps_problem_gps_off
    GpsIndicator.Reason.BACKGROUND_PERMISSION -> R.string.gps_problem_background
    GpsIndicator.Reason.NOTIFICATIONS -> R.string.gps_problem_notifications
    GpsIndicator.Reason.BATTERY_OPTIMIZATION -> R.string.gps_problem_battery
    GpsIndicator.Reason.CLOCK_SKEW -> R.string.gps_problem_clock
    GpsIndicator.Reason.SERVICE_STOPPED -> R.string.gps_problem_service
}

private fun GpsIndicator.Reason.actionRes(): Int = when (this) {
    GpsIndicator.Reason.GPS_OFF -> R.string.gps_action_enable
    GpsIndicator.Reason.CLOCK_SKEW -> R.string.gps_action_adjust
    GpsIndicator.Reason.SERVICE_STOPPED -> R.string.gps_action_resume
    else -> R.string.gps_action_review
}

