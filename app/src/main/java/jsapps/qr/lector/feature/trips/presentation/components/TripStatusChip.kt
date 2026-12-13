package jsapps.qr.lector.feature.trips.presentation.components

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import jsapps.qr.lector.R
import jsapps.qr.lector.feature.trips.domain.TripStatus
import jsapps.qr.lector.presentation.theme.extendedColors

/**
 * [label] es `estatus_nombre` del servidor; si es null (el estatus cambió en el celular) se usa el texto propio. El color
 * sale de la `clave` del estatus.
 */
@Composable
fun TripStatusChip(status: TripStatus, label: String?, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (status) {
        TripStatus.SCHEDULED -> colors.secondaryContainer to colors.onSecondaryContainer
        TripStatus.CONFIRMED -> colors.primaryContainer to colors.onPrimaryContainer
        TripStatus.TO_START -> colors.tertiaryContainer to colors.onTertiaryContainer
        TripStatus.IN_PROGRESS -> MaterialTheme.extendedColors.let { it.successContainer to it.onSuccessContainer }
        TripStatus.FINISHED -> colors.surfaceContainerHighest to colors.onSurfaceVariant
        TripStatus.CANCELLED -> colors.errorContainer to colors.onErrorContainer
        TripStatus.OTHER -> colors.surfaceVariant to colors.onSurfaceVariant
    }
    StatusPill(label = label ?: stringResource(status.labelRes()), container = container, content = content, modifier = modifier)
}

@StringRes
fun TripStatus.labelRes(): Int = when (this) {
    TripStatus.SCHEDULED -> R.string.status_scheduled
    TripStatus.CONFIRMED -> R.string.status_confirmed
    TripStatus.TO_START -> R.string.status_to_start
    TripStatus.IN_PROGRESS -> R.string.status_in_progress
    TripStatus.FINISHED -> R.string.status_finished
    TripStatus.CANCELLED -> R.string.status_cancelled
    TripStatus.OTHER -> R.string.status_other
}

/** Al cambiar de estatus el color pasa de uno a otro en lugar de saltar. */
@Composable
private fun StatusPill(label: String, container: Color, content: Color, modifier: Modifier) {
    val animatedContainer by animateColorAsState(container, label = "statusContainer")
    val animatedContent by animateColorAsState(content, label = "statusContent")
    Surface(
        color = animatedContainer,
        contentColor = animatedContent,
        shape = MaterialTheme.shapes.small,
        modifier = modifier.animateContentSize(),
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}
