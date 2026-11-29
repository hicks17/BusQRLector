package jsapps.qr.lector

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import dagger.hilt.android.AndroidEntryPoint
import jsapps.qr.lector.R
import jsapps.qr.lector.core.session.SessionStatus
import jsapps.qr.lector.feature.auth.presentation.login.LogInScreen
import jsapps.qr.lector.feature.auth.presentation.login.LogInScreenVM
import jsapps.qr.lector.feature.location.presentation.permissions.PermissionsScreen
import jsapps.qr.lector.feature.location.presentation.permissions.PermissionsViewModel
import jsapps.qr.lector.feature.location.presentation.status.GpsStatusViewModel
import jsapps.qr.lector.presentation.navigation.LogInScreen
import jsapps.qr.lector.presentation.navigation.MainTabScreen
import jsapps.qr.lector.presentation.navigation.PermissionsScreen
import jsapps.qr.lector.presentation.navigation.QRCodeScannerScreen
import jsapps.qr.lector.presentation.navigation.ServiceDetailScreen
import jsapps.qr.lector.presentation.navigation.SignInScreen
import jsapps.qr.lector.presentation.navigation.rootPopTransitionSpec
import jsapps.qr.lector.presentation.navigation.rootTransitionSpec
import jsapps.qr.lector.presentation.screens.scanner.ScannerCameraScreen
import jsapps.qr.lector.presentation.screens.SignInScreen
import jsapps.qr.lector.presentation.theme.BusQRLectorTheme
import jsapps.qr.lector.feature.trips.presentation.detail.ServiceDetail
import jsapps.qr.lector.presentation.screens.scanner.ScanViewModel
import jsapps.qr.lector.feature.trips.presentation.detail.ServiceDetailVM
import jsapps.qr.lector.feature.trips.presentation.incident.TripIncidentScreen
import jsapps.qr.lector.feature.trips.presentation.incident.TripIncidentViewModel
import jsapps.qr.lector.feature.trips.presentation.note.TripNoteScreen
import jsapps.qr.lector.feature.trips.presentation.note.TripNoteViewModel
import jsapps.qr.lector.presentation.navigation.TripIncidentScreen
import jsapps.qr.lector.presentation.navigation.TripNoteScreen

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    // De la Activity: con uno por pantalla, la tarjeta del GPS se volvería a animar cada vez que se abre un viaje.
    private val gpsStatusViewModel: GpsStatusViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        enableEdgeToEdge()
        setContent {
            val backStack = rememberSaveable(
                saver = listSaver<MutableList<Any>, Any>(
                    save = { it.toList() },
                    restore = { it.toMutableStateList() }
                )
            ) { mutableStateListOf<Any>() }

            // La raíz sigue al estado de sesión: login, logout y 401 (desde cualquier pantalla o worker)
            // cambian la sesión y aquí se reacomoda el back stack.
            val sessionStatus by mainViewModel.sessionStatus.collectAsStateWithLifecycle()
            val needsOnboarding by mainViewModel.needsPermissionsOnboarding.collectAsStateWithLifecycle()
            val tripToOpen by mainViewModel.tripToOpen.collectAsStateWithLifecycle()
            // Aviso para el detalle al volver de Notas / Incidencias ("Nota registrada"); id de string para que sobreviva
            // a la rotación.
            var tripFeedback by rememberSaveable { mutableStateOf<Int?>(null) }
            LaunchedEffect(sessionStatus) {
                backStack.syncWith(sessionStatus)
            }
            // §4.1: "si es la primera vez, abre el asistente de permisos".
            LaunchedEffect(sessionStatus, needsOnboarding) {
                if (sessionStatus is SessionStatus.Active && needsOnboarding == true && backStack.none { it is PermissionsScreen }) {
                    backStack.add(PermissionsScreen)
                }
            }
            LaunchedEffect(sessionStatus, tripToOpen) {
                val tripId = tripToOpen ?: return@LaunchedEffect
                if (sessionStatus !is SessionStatus.Active) return@LaunchedEffect
                if (backStack.lastOrNull() != ServiceDetailScreen(tripId)) backStack.add(ServiceDetailScreen(tripId))
                mainViewModel.consumeTripToOpen()
            }

            BusQRLectorTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (backStack.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize(),
                            contentAlignment = Alignment.Center,

                        ) {
                            CircularProgressIndicator()
                        }
                        return@Surface
                    }
                    NavDisplay(
                        backStack = backStack,
                        onBack = { backStack.removeLastOrNull() },
                        transitionSpec = rootTransitionSpec(),
                        popTransitionSpec = rootPopTransitionSpec(),
                        entryDecorators = listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            // Sin esto cada hiltViewModel() vivía lo mismo que la Activity: el detalle del viaje B
                            // reusaba el ViewModel del viaje A y el login conservaba el estado tras un logout.
                            rememberViewModelStoreNavEntryDecorator(),
                        ),
                        entryProvider = { key ->
                            when (key) {
                                is LogInScreen -> NavEntry(key) {
                                    // Pasamos callbacks para manejar la navegación desde la pantalla
                                    val viewModel = hiltViewModel<LogInScreenVM>()
                                    LogInScreen(viewModel = viewModel) {
                                        backStack.add(SignInScreen)
                                    }
                                }

                                is SignInScreen -> NavEntry(key) {
                                    // Función heredada sin endpoint: no crea sesión, así que regresa al login.
                                    SignInScreen {
                                        backStack.removeLastOrNull()
                                    }
                                }

                                is MainTabScreen -> NavEntry(key) {
                                    MainTabScreen(
                                        gpsStatusViewModel = gpsStatusViewModel,
                                        goToDetailScreen = { backStack.add(ServiceDetailScreen(it)) },
                                        goToPermissions = { backStack.openPermissions() },
                                    )
                                }

                                is QRCodeScannerScreen -> NavEntry(key) {
                                    val viewModel = hiltViewModel<ScanViewModel>()
                                    ScannerCameraScreen(viewModel, key.serviceId) {
                                        if (backStack.lastOrNull() is QRCodeScannerScreen) {
                                            backStack.removeLastOrNull()
                                        }
                                    }
                                }

                                is ServiceDetailScreen -> NavEntry(key) {
                                    val viewModel = hiltViewModel<ServiceDetailVM, ServiceDetailVM.Factory>(
                                        creationCallback = { factory -> factory.create(key.tripId) }
                                    )
                                    ServiceDetail(
                                        serviceDetailVM = viewModel,
                                        gpsStatusViewModel = gpsStatusViewModel,
                                        onBack = { backStack.removeLastOrNull() },
                                        onOpenPermissions = { backStack.openPermissions() },
                                        onOpenNote = { backStack.add(TripNoteScreen(key.tripId)) },
                                        onOpenIncident = { backStack.add(TripIncidentScreen(key.tripId)) },
                                        feedback = tripFeedback,
                                        onFeedbackShown = { tripFeedback = null },
                                    )
                                }

                                is TripNoteScreen -> NavEntry(key) {
                                    val viewModel = hiltViewModel<TripNoteViewModel, TripNoteViewModel.Factory>(
                                        creationCallback = { factory -> factory.create(key.tripId) }
                                    )
                                    TripNoteScreen(
                                        viewModel = viewModel,
                                        onClose = { backStack.removeIfLast(key) },
                                        onSent = {
                                            tripFeedback = R.string.note_saved
                                            backStack.removeIfLast(key)
                                        },
                                    )
                                }

                                is TripIncidentScreen -> NavEntry(key) {
                                    val viewModel = hiltViewModel<TripIncidentViewModel, TripIncidentViewModel.Factory>(
                                        creationCallback = { factory -> factory.create(key.tripId) }
                                    )
                                    TripIncidentScreen(
                                        viewModel = viewModel,
                                        onClose = { backStack.removeIfLast(key) },
                                        onSent = {
                                            tripFeedback = R.string.incident_saved
                                            backStack.removeIfLast(key)
                                        },
                                    )
                                }

                                is PermissionsScreen -> NavEntry(key) {
                                    PermissionsScreen(viewModel = hiltViewModel<PermissionsViewModel>()) {
                                        if (backStack.lastOrNull() is PermissionsScreen) backStack.removeLastOrNull()
                                    }
                                }

                                else -> {
                                    error("Unknown route: $key")
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        mainViewModel.onAppForeground()
    }

    /** Notificación propia (servicio de ubicación, "reanudar", aviso en primer plano) o push "Viaje no confirmado". */
    private fun handleIntent(intent: Intent?) {
        TripLaunch.consume(intent)?.let(mainViewModel::openTrip)
    }
}

/** Un doble toque en "Cerrar" o un envío tardío no deben sacar también la pantalla de abajo. */
private fun MutableList<Any>.removeIfLast(key: Any) {
    if (lastOrNull() == key) removeAt(lastIndex)
}

private fun MutableList<Any>.openPermissions() {
    if (lastOrNull() !is PermissionsScreen) add(PermissionsScreen)
}

private fun MutableList<Any>.syncWith(status: SessionStatus) {
    when (status) {
        SessionStatus.Loading -> Unit
        is SessionStatus.Active -> if (isEmpty() || any { it.isAuthRoute() }) {
            clear()
            add(MainTabScreen)
        }
        is SessionStatus.Inactive -> if (isEmpty() || any { !it.isAuthRoute() }) {
            clear()
            add(LogInScreen)
        }
    }
}

private fun Any.isAuthRoute() = this is LogInScreen || this is SignInScreen
