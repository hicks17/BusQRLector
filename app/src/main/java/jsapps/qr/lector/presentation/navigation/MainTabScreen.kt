package jsapps.qr.lector.presentation.navigation

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Menu
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import jsapps.qr.lector.presentation.components.AppDrawerContent
import jsapps.qr.lector.presentation.screens.directory.DirectoryScreen
import androidx.compose.ui.res.stringResource
import jsapps.qr.lector.R
import jsapps.qr.lector.feature.location.presentation.status.GpsStatusHost
import jsapps.qr.lector.feature.location.presentation.status.GpsStatusViewModel
import jsapps.qr.lector.feature.location.presentation.status.rememberGpsActionHandler
import jsapps.qr.lector.feature.profile.presentation.ProfileScreen
import jsapps.qr.lector.presentation.screens.RegisterLogScreen
import jsapps.qr.lector.feature.trips.presentation.list.ServicesScreen
import jsapps.qr.lector.presentation.screens.settings.SettingsScreen
import kotlinx.coroutines.launch

data class MenuItem(
    val title: String,
    val route: Any,
    val icon: @Composable () -> Unit

)
/** Orden de la barra inferior. Abre en Servicios: después del login el operador ve sus viajes del día (§3). */
private enum class Tab(@param:StringRes val title: Int, val root: Any) {
    SERVICES(R.string.tab_trips, ServicesScreen),
    REGISTERS(R.string.tab_registers, RegistersScreen),
    PROFILE(R.string.tab_profile, ProfileScreen),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTabScreen(
    gpsStatusViewModel: GpsStatusViewModel,
    goToDetailScreen: (Long) -> Unit,
    goToPermissions: () -> Unit,
) {
    val gpsIndicator by gpsStatusViewModel.indicator.collectAsStateWithLifecycle()
    val onGpsAction = rememberGpsActionHandler(gpsStatusViewModel, goToPermissions)
    var selectedTab by rememberSaveable { mutableStateOf(Tab.SERVICES) }

    val profileBackStack = rememberSaveable { mutableStateListOf<Any>(ProfileScreen) }
    val servicesBackStack = rememberSaveable { mutableStateListOf<Any>(ServicesScreen) }
    val registersBackStack = rememberSaveable { mutableStateListOf<Any>(RegistersScreen) }

    fun backStackOf(tab: Tab) = when (tab) {
        Tab.PROFILE -> profileBackStack
        Tab.SERVICES -> servicesBackStack
        Tab.REGISTERS -> registersBackStack
    }

    val currentBackStack = backStackOf(selectedTab)

    // Cada navegacion al bottom bar mata el stack del tab destino:
    // siempre se vuelve a su pantalla raiz, sea el tab actual u otro.
    fun onTabSelected(tab: Tab) {
        val stack = backStackOf(tab)
        if (stack.size > 1) {
            stack.clear()
            stack.add(tab.root)
        }
        selectedTab = tab
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BackHandler(enabled = currentBackStack.size > 1 || selectedTab != Tab.SERVICES) {
        if (currentBackStack.size > 1) {
            currentBackStack.removeAt(currentBackStack.size - 1)
        } else {
            selectedTab = Tab.SERVICES
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawerContent(
                onItemClick = { route ->
                    scope.launch { drawerState.close() }
                    currentBackStack.add(route)
                },
                onLoggedOut = {
                    scope.launch { drawerState.close() }
                }
            )
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        // Título dinámico: si hay algo apilado sobre la raíz del tab,
                        // podrías mostrar el título de esa pantalla en vez del tab.
                        Text(stringResource(selectedTab.title))
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = stringResource(R.string.menu_open))
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        val label = stringResource(tab.title)
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { onTabSelected(tab) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(label) },
                        )
                    }
                }
            }
        ) { innerPadding ->
            GpsStatusHost(
                indicator = gpsIndicator,
                onAction = onGpsAction,
                modifier = Modifier.padding(innerPadding),
            ) {
                NavDisplay(
                    backStack = currentBackStack,
                    onBack = { if (currentBackStack.size > 1) currentBackStack.removeAt(currentBackStack.size - 1) },
                    entryProvider = { key ->
                        when (key) {
                            is ProfileScreen -> NavEntry(key) {
                                ProfileScreen(viewModel = hiltViewModel(), onOpenPermissions = goToPermissions)
                            }
                            is ServicesScreen -> NavEntry(key) {
                                ServicesScreen(hiltViewModel(), goToDetail = goToDetailScreen)
                            }
                            is RegistersScreen -> NavEntry(key) { RegisterLogScreen() }
                            is SettingsScreen -> NavEntry(key) { SettingsScreen() }
                            is FuelTicketsScreen -> NavEntry(key) {
                                Box(modifier = Modifier.fillMaxSize(),contentAlignment = Alignment.Center) {
                                    Text(stringResource(R.string.menu_fuel_tickets))
                                }
                            }
                            is DirectoryScreen -> NavEntry(key) { DirectoryScreen() }
                            else -> error("Ruta desconocida")
                        }
                    }
                )
            }
        }
    }
}

private val Tab.icon: ImageVector
    get() = when (this) {
        Tab.SERVICES -> Icons.Default.DirectionsBus
        Tab.REGISTERS -> Icons.Default.History
        Tab.PROFILE -> Icons.Default.Person
    }
