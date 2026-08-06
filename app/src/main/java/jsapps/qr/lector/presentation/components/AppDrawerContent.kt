package jsapps.qr.lector.presentation.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import jsapps.qr.lector.presentation.navigation.DirectoryScreen
import jsapps.qr.lector.presentation.navigation.FuelTicketsScreen
import jsapps.qr.lector.presentation.navigation.SettingsScreen

@Composable
fun AppDrawerContent(onItemClick: (Any) -> Unit) {
    ModalDrawerSheet {
        Spacer(Modifier.height(12.dp))
        Text(
            "Menú",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(8.dp))
        HorizontalDivider()

        NavigationDrawerItem(
            label = { Text("Ajustes") },
            selected = false,
            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
            onClick = { onItemClick(SettingsScreen) },
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            label = { Text("Tickets de combustible") },
            selected = false,
            icon = { Icon(Icons.Default.LocalGasStation, contentDescription = null) },
            onClick = {

                onItemClick(FuelTicketsScreen)
            },
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            label = { Text("Directorio") },
            selected = false,
            icon = { Icon(Icons.Default.ContactPhone, contentDescription = null) },
            onClick = { onItemClick(DirectoryScreen) },
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    }
}