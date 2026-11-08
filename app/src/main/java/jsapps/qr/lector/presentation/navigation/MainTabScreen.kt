package jsapps.qr.lector.presentation.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import jsapps.qr.lector.presentation.components.AppDrawerContent
import jsapps.qr.lector.presentation.screens.directory.DirectoryScreen
import jsapps.qr.lector.presentation.screens.home.HomeScreen
import jsapps.qr.lector.presentation.screens.RegisterLogScreen
import jsapps.qr.lector.presentation.screens.services.ServicesScreen
import jsapps.qr.lector.presentation.screens.settings.SettingsScreen
import kotlinx.coroutines.launch

data class MenuItem(
    val title: String,
    val route: Any,
    val icon: @Composable () -> Unit

)
private enum class Tab(val title: String, val root: Any) {
    HOME("Inicio", HomeScreen),
    SERVICES("Servicios", ServicesScreen),
    REGISTERS("Registros", RegistersScreen)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTabScreen(goToDetailScreen: (Int) -> Unit, onLogout: () -> Unit) {
    var selectedTab by rememberSaveable { mutableStateOf(Tab.HOME) }

    val homeBackStack = rememberSaveable { mutableStateListOf<Any>(HomeScreen) }
    val servicesBackStack = rememberSaveable { mutableStateListOf<Any>(ServicesScreen) }
    val registersBackStack = rememberSaveable { mutableStateListOf<Any>(RegistersScreen) }

    fun backStackOf(tab: Tab) = when (tab) {
        Tab.HOME -> homeBackStack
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

    BackHandler(enabled = currentBackStack.size > 1 || selectedTab != Tab.HOME) {
        if (currentBackStack.size > 1) {
            currentBackStack.removeAt(currentBackStack.size - 1)
        } else {
            selectedTab = Tab.HOME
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
                    onLogout()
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
                        Text(selectedTab.title)
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Abrir menú")
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = selectedTab == Tab.HOME,
                        onClick = { onTabSelected(Tab.HOME) },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Inicio") },
                        label = { Text("Inicio") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == Tab.SERVICES,
                        onClick = { onTabSelected(Tab.SERVICES) },
                        icon = { Icon(Icons.Default.DirectionsBus, contentDescription = "Servicios") },
                        label = { Text("Servicios") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == Tab.REGISTERS,
                        onClick = { onTabSelected(Tab.REGISTERS) },
                        icon = { Icon(Icons.Default.History, contentDescription = "Registros") },
                        label = { Text("Registros") }
                    )
                }
            }
        ) { innerPadding ->
            NavDisplay(
                modifier = Modifier.padding(innerPadding),
                backStack = currentBackStack,
                onBack = { if (currentBackStack.size > 1) currentBackStack.removeAt(currentBackStack.size - 1) },
                entryProvider = { key ->
                    when (key) {
                        is HomeScreen -> NavEntry(key) { HomeScreen(hiltViewModel()) }
                        is ServicesScreen -> NavEntry(key) {
                            ServicesScreen(hiltViewModel()) { goToDetailScreen(it) }
                        }
                        is RegistersScreen -> NavEntry(key) { RegisterLogScreen() }
                        is SettingsScreen -> NavEntry(key) { SettingsScreen() }
                        is FuelTicketsScreen -> NavEntry(key) {
                            Box(modifier = Modifier.fillMaxSize(),contentAlignment = Alignment.Center) {
                                Text("Tickets de combustible")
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
