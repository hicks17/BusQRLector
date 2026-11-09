package jsapps.qr.lector.feature.location.presentation.permissions

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jsapps.qr.lector.R
import jsapps.qr.lector.core.device.DeviceStatus
import jsapps.qr.lector.presentation.theme.extendedColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(viewModel: PermissionsViewModel, onClose: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel) { viewModel.closeEvents.collect { onClose() } }
    // Los permisos se pueden cambiar en Ajustes sin volver por aquí: se releen cada vez que la pantalla regresa.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    val notificationsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.onSystemResult(PermissionStep.NOTIFICATIONS)
    }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        viewModel.onSystemResult(PermissionStep.LOCATION)
    }
    val backgroundLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.onSystemResult(PermissionStep.BACKGROUND_LOCATION)
    }
    val settingsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.refresh()
    }
    val notificationSettingsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.onSystemResult(PermissionStep.NOTIFICATIONS)
    }
    val batteryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.onSystemResult(PermissionStep.BATTERY)
    }

    val requestNotifications = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            notificationSettingsLauncher.launch(notificationSettingsIntent(context))
        }
    }
    val requestLocation = {
        locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    val requestBackground = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            backgroundLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }
    }
    val requestBattery = {
        // Algunos fabricantes no tienen la pantalla directa: entonces se abre la lista general de optimización.
        try {
            batteryLauncher.launch(batteryOptimizationIntent(context))
        } catch (_: ActivityNotFoundException) {
            batteryLauncher.launch(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }
    val openAppSettings = { settingsLauncher.launch(appSettingsIntent(context)) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.permissions_title)) },
                navigationIcon = {
                    IconButton(onClick = viewModel::onFinish) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (state.step) {
                PermissionStep.NOTIFICATIONS -> StepContent(
                    icon = Icons.Outlined.Notifications,
                    title = stringResource(R.string.permission_notifications_title),
                    body = stringResource(R.string.permission_notifications_body),
                    primary = stringResource(R.string.permission_allow),
                    onPrimary = requestNotifications,
                    onLater = { viewModel.onSkip(PermissionStep.NOTIFICATIONS) },
                )
                PermissionStep.DISCLOSURE -> StepContent(
                    icon = Icons.Outlined.PrivacyTip,
                    title = stringResource(R.string.disclosure_title),
                    body = stringResource(R.string.disclosure_body),
                    primary = stringResource(R.string.disclosure_accept),
                    onPrimary = viewModel::onAcceptDisclosure,
                    later = stringResource(R.string.disclosure_decline),
                    onLater = { viewModel.onSkip(PermissionStep.DISCLOSURE) },
                )
                PermissionStep.LOCATION -> StepContent(
                    icon = Icons.Outlined.MyLocation,
                    title = stringResource(R.string.permission_location_title),
                    body = stringResource(R.string.permission_location_body),
                    primary = stringResource(R.string.permission_allow),
                    onPrimary = requestLocation,
                    onLater = { viewModel.onSkip(PermissionStep.LOCATION) },
                )
                PermissionStep.BACKGROUND_LOCATION -> StepContent(
                    icon = Icons.Outlined.LocationOn,
                    title = stringResource(R.string.permission_background_title),
                    body = stringResource(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) R.string.permission_background_body_settings
                        else R.string.permission_background_body_dialog
                    ),
                    primary = stringResource(R.string.permission_background_action),
                    onPrimary = requestBackground,
                    onLater = { viewModel.onSkip(PermissionStep.BACKGROUND_LOCATION) },
                )
                PermissionStep.BATTERY -> StepContent(
                    icon = Icons.Outlined.BatteryAlert,
                    title = stringResource(R.string.permission_battery_title),
                    body = stringResource(R.string.permission_battery_body) + "\n\n" + stringResource(state.guide.textRes),
                    primary = stringResource(R.string.permission_battery_action),
                    onPrimary = requestBattery,
                    onLater = { viewModel.onSkip(PermissionStep.BATTERY) },
                    extra = {
                        TextButton(onClick = { context.openUrl(state.guide.url) }) {
                            Text(stringResource(R.string.permission_battery_guide_link))
                        }
                    },
                )
                PermissionStep.SUMMARY -> Summary(
                    status = state.status,
                    disclosureAccepted = state.disclosureAccepted,
                    // En el resumen ya se pidió una vez: el sistema suele negar en automático, así que se abren los ajustes.
                    onNotifications = { notificationSettingsLauncher.launch(notificationSettingsIntent(context)) },
                    onLocation = { if (state.disclosureAccepted) openAppSettings() else viewModel.onAcceptDisclosureFromSummary() },
                    onBackground = openAppSettings,
                    onBattery = requestBattery,
                    onDone = viewModel::onFinish,
                )
            }
        }
    }
}

@Composable
private fun StepContent(
    icon: ImageVector,
    title: String,
    body: String,
    primary: String,
    onPrimary: () -> Unit,
    onLater: () -> Unit,
    later: String = stringResource(R.string.permission_later),
    extra: @Composable () -> Unit = {},
) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
    Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
    Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    extra()
    Spacer(modifier = Modifier.size(8.dp))
    Button(onClick = onPrimary, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(primary) }
    OutlinedButton(onClick = onLater, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(later) }
}

@Composable
private fun Summary(
    status: DeviceStatus,
    disclosureAccepted: Boolean,
    onNotifications: () -> Unit,
    onLocation: () -> Unit,
    onBackground: () -> Unit,
    onBattery: () -> Unit,
    onDone: () -> Unit,
) {
    Text(
        stringResource(R.string.permissions_summary_title),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        stringResource(R.string.permissions_summary_body),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    SummaryRow(stringResource(R.string.permission_row_notifications), status.notificationsEnabled, onNotifications)
    HorizontalDivider()
    SummaryRow(stringResource(R.string.permission_row_location), status.fineLocation, onLocation)
    HorizontalDivider()
    SummaryRow(stringResource(R.string.permission_row_background), status.backgroundLocation, onBackground)
    HorizontalDivider()
    SummaryRow(stringResource(R.string.permission_row_battery), status.ignoringBatteryOptimizations, onBattery)
    if (!disclosureAccepted && !status.fineLocation) {
        Text(
            stringResource(R.string.permissions_disclosure_pending),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
    Spacer(modifier = Modifier.size(8.dp))
    Button(onClick = onDone, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.permissions_done)) }
}

@Composable
private fun SummaryRow(label: String, ok: Boolean, onFix: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Icon(
            if (ok) Icons.Default.CheckCircle else Icons.Outlined.Cancel,
            contentDescription = stringResource(if (ok) R.string.permission_granted else R.string.permission_missing),
            tint = if (ok) MaterialTheme.extendedColors.success else MaterialTheme.colorScheme.error,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (!ok) TextButton(onClick = onFix) { Text(stringResource(R.string.permission_fix)) }
    }
}

private fun notificationSettingsIntent(context: Context) =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

private fun appSettingsIntent(context: Context) =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))

/** Exclusión directa de la optimización de batería (§6.2). Play revisa este uso: se justifica como rastreo de flota. */
@SuppressLint("BatteryLife")
private fun batteryOptimizationIntent(context: Context): Intent =
    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, "package:${context.packageName}".toUri())

private fun Context.openUrl(url: String) {
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
