package jsapps.qr.lector.feature.location.presentation.status

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jsapps.qr.lector.R
import jsapps.qr.lector.feature.location.domain.GpsIndicator
import jsapps.qr.lector.presentation.theme.extendedColors

/** Barra fija del GPS (§4.9): verde, amarillo, rojo con acción, o gris fuera de viaje. */
@Composable
fun GpsStatusBar(
    onOpenPermissions: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GpsStatusViewModel = hiltViewModel(),
) {
    val indicator by viewModel.indicator.collectAsStateWithLifecycle()
    val context = LocalContext.current
    GpsStatusContent(
        indicator = indicator,
        onAction = { reason ->
            when (reason) {
                GpsIndicator.Reason.GPS_OFF ->
                    runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
                GpsIndicator.Reason.CLOCK_SKEW ->
                    runCatching { context.startActivity(Intent(Settings.ACTION_DATE_SETTINGS)) }
                GpsIndicator.Reason.SERVICE_STOPPED -> viewModel.restartTracking()
                else -> onOpenPermissions()
            }
        },
        modifier = modifier,
    )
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
    Surface(color = container, contentColor = content, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .padding(start = 16.dp, end = 8.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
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

