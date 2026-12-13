package jsapps.qr.lector.feature.trips.presentation.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import jsapps.qr.lector.R
import jsapps.qr.lector.feature.trips.domain.GoogleMapsRoute
import jsapps.qr.lector.feature.trips.domain.RouteOrigin
import jsapps.qr.lector.feature.trips.domain.TripStop
import jsapps.qr.lector.feature.trips.presentation.components.TripFormat
import kotlinx.coroutines.launch

/** Antes de abrir Google Maps: desde la ubicación actual o desde una parada (ya está en ella o arranca ahí). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RouteOriginSheet(
    stops: List<TripStop>,
    onPick: (RouteOrigin) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val ordered = remember(stops) { stops.sortedBy { it.order } }

    fun pick(origin: RouteOrigin) {
        onPick(origin)
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item(key = "header") {
                Text(
                    text = stringResource(R.string.route_origin_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.route_origin_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 8.dp),
                )
            }
            item(key = "current") {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.route_origin_current)) },
                    supportingContent = { Text(stringResource(R.string.route_origin_current_body)) },
                    leadingContent = { Icon(Icons.Outlined.MyLocation, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .clickable(role = Role.Button) { pick(RouteOrigin.CurrentLocation) },
                )
            }
            item(key = "divider") {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
                Text(
                    text = stringResource(R.string.route_origin_from_stop),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
            }
            items(ordered, key = { it.id }) { stop ->
                val supporting = when {
                    stop.isRegistered -> listOfNotNull(
                        stringResource(R.string.route_origin_stop_registered),
                        TripFormat.time(stop.arrivedAt),
                    ).joinToString(" · ")
                    else -> TripFormat.time(stop.estimatedTime)?.let { stringResource(R.string.stop_estimated, it) }
                }
                ListItem(
                    headlineContent = { Text(stop.name ?: stringResource(R.string.stop_unnamed, stop.order)) },
                    supportingContent = supporting?.let { { Text(it) } },
                    leadingContent = { StopNumber(order = stop.order, registered = stop.isRegistered) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .clickable(role = Role.Button) { pick(RouteOrigin.FromStop(stop.order)) },
                )
            }
            if (ordered.size > GoogleMapsRoute.MAX_WAYPOINTS + 1) {
                item(key = "limit") {
                    Text(
                        text = stringResource(R.string.route_origin_limit),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}
