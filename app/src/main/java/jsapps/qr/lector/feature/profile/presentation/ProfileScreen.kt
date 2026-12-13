package jsapps.qr.lector.feature.profile.presentation

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jsapps.qr.lector.R
import jsapps.qr.lector.core.device.DeviceStatus
import jsapps.qr.lector.feature.location.presentation.permissions.ManufacturerGuide
import jsapps.qr.lector.presentation.components.LogoutConfirmDialog
import jsapps.qr.lector.presentation.theme.BusQRLectorTheme
import jsapps.qr.lector.presentation.theme.extendedColors
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ProfileScreen(viewModel: ProfileViewModel, onOpenPermissions: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProfileContent(state = state, actions = viewModel, onOpenPermissions = onOpenPermissions)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileContent(state: ProfileUiState, actions: ProfileActions, onOpenPermissions: () -> Unit) {
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = actions::refresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ProfileHeader(name = state.operatorName, employeeNumber = state.employeeNumber)

            state.profileError?.let { error ->
                ErrorNotice(message = error.asString(), onRetry = actions::refresh)
            }

            InfoCard(
                icon = Icons.Default.DirectionsBus,
                label = stringResource(R.string.profile_unit_label),
                value = state.unitLabel ?: stringResource(R.string.profile_no_unit),
            )
            InfoCard(
                icon = Icons.Default.Business,
                label = stringResource(R.string.profile_company_label),
                value = state.companyName ?: stringResource(R.string.profile_unknown),
            )

            PermissionsCard(
                checks = state.permissionChecks,
                onReview = onOpenPermissions,
                onBatteryGuide = actions::onShowBatteryGuide,
            )

            DeviceCard(state = state)

            OutlinedButton(
                onClick = actions::onLogoutClick,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.profile_logout))
            }
        }
    }

    if (state.showLogoutDialog) {
        LogoutConfirmDialog(
            isLoading = state.isLoggingOut,
            pendingActions = state.pendingData,
            onConfirm = actions::onConfirmLogout,
            onDismiss = actions::onDismissLogout,
        )
    }

    if (state.showBatteryGuide) {
        BatteryGuideDialog(guide = state.batteryGuide, onDismiss = actions::onDismissBatteryGuide)
    }
}

@Composable
private fun ProfileHeader(name: String?, employeeNumber: String?) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        // La API no tiene foto: iniciales sobre el color primario.
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
        ) {
            Text(
                text = initials(name),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Spacer(Modifier.width(16.dp))
        Column {
            Text(
                text = name ?: stringResource(R.string.profile_unknown),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            employeeNumber?.let {
                Text(
                    text = stringResource(R.string.profile_employee_number, it),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ErrorNotice(message: String, onRetry: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 8.dp)) {
            Column(modifier = Modifier.weight(1f).padding(vertical = 12.dp)) {
                Text(stringResource(R.string.profile_refresh_error), style = MaterialTheme.typography.titleSmall)
                Text(message, style = MaterialTheme.typography.bodyMedium)
            }
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.action_retry), color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
    }
}

@Composable
private fun InfoCard(icon: ImageVector, label: String, value: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp).semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun PermissionsCard(checks: List<PermissionCheck>, onReview: () -> Unit, onBatteryGuide: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(R.string.profile_permissions_title))
            checks.forEach { PermissionRow(it) }
            FilledTonalButton(onClick = onReview, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.profile_review_permissions))
            }
            TextButton(onClick = onBatteryGuide, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.BatterySaver, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.profile_battery_guide))
            }
        }
    }
}

@Composable
private fun PermissionRow(check: PermissionCheck) {
    val extended = MaterialTheme.extendedColors
    val label = stringResource(check.kind.labelRes())
    val status = stringResource(if (check.ok) R.string.profile_permission_ok else R.string.profile_permission_missing)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 32.dp)
            .semantics(mergeDescendants = true) {},
    ) {
        Icon(
            imageVector = if (check.ok) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
            contentDescription = null,
            tint = if (check.ok) extended.success else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            status,
            style = MaterialTheme.typography.labelLarge,
            color = if (check.ok) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun DeviceCard(state: ProfileUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(R.string.profile_device_title))
            DetailRow(stringResource(R.string.profile_app_version), state.appVersion)
            state.deviceIdShort?.let { DetailRow(stringResource(R.string.profile_device_id), "$it…") }
            state.lastHeartbeat?.let { DetailRow(stringResource(R.string.profile_last_heartbeat), it.format(HeartbeatFormatter)) }
            state.serverUrl?.let { DetailRow(stringResource(R.string.profile_server), it) }
            HorizontalDivider()
            DetailRow(stringResource(R.string.profile_pending_data), state.pendingData.toString())
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun BatteryGuideDialog(guide: ManufacturerGuide, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.BatterySaver, contentDescription = null) },
        title = { Text(stringResource(R.string.profile_battery_guide_title)) },
        text = { Text(stringResource(guide.textRes)) },
        confirmButton = {
            TextButton(onClick = {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, guide.url.toUri())) }
                onDismiss()
            }) { Text(stringResource(R.string.profile_battery_guide_open)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}

private fun PermissionCheck.Kind.labelRes(): Int = when (this) {
    PermissionCheck.Kind.PRECISE_LOCATION -> R.string.profile_permission_precise
    PermissionCheck.Kind.BACKGROUND_LOCATION -> R.string.profile_permission_background
    PermissionCheck.Kind.GPS -> R.string.profile_permission_gps
    PermissionCheck.Kind.NOTIFICATIONS -> R.string.profile_permission_notifications
    PermissionCheck.Kind.BATTERY -> R.string.profile_permission_battery
}

private fun initials(name: String?): String =
    name.orEmpty().split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }

private val HeartbeatFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.forLanguageTag("es-MX"))

@Preview(showBackground = true)
@Composable
private fun ProfileContentPreview() {
    BusQRLectorTheme {
        ProfileContent(
            state = ProfileUiState(
                operatorName = "Juan Pérez López",
                employeeNumber = "MTY-OP01",
                companyName = "Transportes del Norte",
                unitName = "MTY-101",
                plates = "ABC-123",
                appVersion = "1.0",
                deviceId = "3f2a7c1e-9b0d-4c55-8a51-0d6b2f6a9e10",
                serverUrl = "http://10.0.2.2:8020/",
                device = DeviceStatus(fineLocation = true, backgroundLocation = false, locationEnabled = true, notificationsEnabled = true),
                pendingData = 3,
            ),
            actions = object : ProfileActions {
                override fun refresh() = Unit
                override fun onShowBatteryGuide() = Unit
                override fun onDismissBatteryGuide() = Unit
                override fun onLogoutClick() = Unit
                override fun onConfirmLogout() = Unit
                override fun onDismissLogout() = Unit
            },
            onOpenPermissions = {},
        )
    }
}
