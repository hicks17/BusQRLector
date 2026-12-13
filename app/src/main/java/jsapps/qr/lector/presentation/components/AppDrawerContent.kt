package jsapps.qr.lector.presentation.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import jsapps.qr.lector.R
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jsapps.qr.lector.presentation.navigation.DirectoryScreen
import jsapps.qr.lector.presentation.navigation.FuelTicketsScreen
import jsapps.qr.lector.presentation.navigation.SettingsScreen

@Composable
fun AppDrawerContent(
    onItemClick: (Any) -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: AppDrawerViewModel = hiltViewModel()
) {
    val showLogoutDialog by viewModel.showLogoutDialog.collectAsStateWithLifecycle()
    val isLoggingOut by viewModel.isLoggingOut.collectAsStateWithLifecycle()
    val pendingActions by viewModel.pendingActions.collectAsStateWithLifecycle()

    ModalDrawerSheet {
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.menu_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(8.dp))
        HorizontalDivider()

        NavigationDrawerItem(
            label = { Text(stringResource(R.string.menu_settings)) },
            selected = false,
            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
            onClick = { onItemClick(SettingsScreen) },
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            label = { Text(stringResource(R.string.menu_fuel_tickets)) },
            selected = false,
            icon = { Icon(Icons.Default.LocalGasStation, contentDescription = null) },
            onClick = {

                onItemClick(FuelTicketsScreen)
            },
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            label = { Text(stringResource(R.string.menu_directory)) },
            selected = false,
            icon = { Icon(Icons.Default.ContactPhone, contentDescription = null) },
            onClick = { onItemClick(DirectoryScreen) },
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        Spacer(Modifier.height(8.dp))
        HorizontalDivider()

        NavigationDrawerItem(
            label = { Text(stringResource(R.string.profile_logout)) },
            selected = false,
            icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
            colors = NavigationDrawerItemDefaults.colors(
                unselectedIconColor = MaterialTheme.colorScheme.error,
                unselectedTextColor = MaterialTheme.colorScheme.error
            ),
            onClick = viewModel::onLogoutClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        Spacer(Modifier.height(12.dp))
    }

    if (showLogoutDialog) {
        LogoutConfirmDialog(
            isLoading = isLoggingOut,
            pendingActions = pendingActions,
            onConfirm = { viewModel.confirmLogout(onLoggedOut = onLoggedOut) },
            onDismiss = viewModel::dismissLogoutDialog
        )
    }
}
