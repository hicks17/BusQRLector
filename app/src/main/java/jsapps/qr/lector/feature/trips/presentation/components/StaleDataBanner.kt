package jsapps.qr.lector.feature.trips.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.SyncProblem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import jsapps.qr.lector.R
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.core.ui.toUiText
import java.time.Instant

/** "Sin conexión — datos de HH:MM" (APP-OPERADOR-NATIVA.md §4.2) o el motivo por el que no se actualizó. */
@Composable
fun StaleDataBanner(error: DataError, fetchedAt: Instant, modifier: Modifier = Modifier) {
    val offline = error == DataError.NoConnection || error == DataError.Timeout
    val time = TripFormat.time(fetchedAt)
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(if (offline) Icons.Outlined.CloudOff else Icons.Outlined.SyncProblem, contentDescription = null)
            Column {
                Text(
                    text = stringResource(if (offline) R.string.stale_offline else R.string.stale_failed, time),
                    style = MaterialTheme.typography.labelLarge,
                )
                if (!offline) {
                    Text(text = error.toUiText().asString(), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
