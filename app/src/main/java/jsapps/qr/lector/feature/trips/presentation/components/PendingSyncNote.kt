package jsapps.qr.lector.feature.trips.presentation.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import jsapps.qr.lector.R

/** "Pendiente de enviar" (APP-OPERADOR-NATIVA.md §9): la acción ya se ve aplicada pero el servidor no la tiene. */
@Composable
fun PendingSyncNote(modifier: Modifier = Modifier) {
    IconNote(
        icon = Icons.Outlined.CloudUpload,
        text = stringResource(R.string.trip_pending_sync),
        color = MaterialTheme.colorScheme.tertiary,
        modifier = modifier,
    )
}

@Composable
fun RejectedActionNote(modifier: Modifier = Modifier) {
    IconNote(
        icon = Icons.Outlined.ErrorOutline,
        text = stringResource(R.string.trip_rejected_action),
        color = MaterialTheme.colorScheme.error,
        modifier = modifier,
    )
}

@Composable
private fun IconNote(icon: ImageVector, text: String, color: Color, modifier: Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}
