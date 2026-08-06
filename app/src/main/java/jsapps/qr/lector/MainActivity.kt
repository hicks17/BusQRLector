package jsapps.qr.lector

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import dagger.hilt.android.AndroidEntryPoint
import jsapps.qr.lector.presentation.navigation.LogInScreen
import jsapps.qr.lector.presentation.navigation.MainTabScreen
import jsapps.qr.lector.presentation.navigation.QRCodeScannerScreen
import jsapps.qr.lector.presentation.navigation.ServiceDetailScreen
import jsapps.qr.lector.presentation.navigation.SignInScreen
import jsapps.qr.lector.presentation.screens.scanner.ScannerCameraScreen
import jsapps.qr.lector.presentation.screens.SignInScreen
import jsapps.qr.lector.presentation.theme.BusQRLectorTheme
import jsapps.qr.lector.presentation.screens.login.LogInScreen
import jsapps.qr.lector.presentation.screens.serviceDetail.ServiceDetail
import jsapps.qr.lector.presentation.screens.scanner.ScanViewModel
import jsapps.qr.lector.presentation.screens.serviceDetail.ServiceDetailVM

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Simulamos el estado de login. En una app real vendría de un ViewModel o DataStore.
            val isUserLogged by remember { mutableStateOf(false) }

            val backStack = rememberSaveable(
                saver = listSaver<MutableList<Any>, Any>(
                    save = { it.toList() },
                    restore = { it.toMutableStateList() }
                )
            ) {
                if (isUserLogged) {
                    mutableStateListOf(MainTabScreen)
                } else {
                    mutableStateListOf(LogInScreen)
                }
            }

            BusQRLectorTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val paddingModifier = Modifier.padding(innerPadding)
                    NavDisplay(
                        backStack = backStack,
                        onBack = { backStack.removeLastOrNull() },
                        /*transitionSpec = {
                            if (this is QRCodeScannerScreen || this::class == QRCodeScannerScreen::class) {
                                androidx.compose.animation.EnterTransition.None togetherWith
                                        androidx.compose.animation.ExitTransition.None
                            } else {
                            slideInHorizontally(
                                animationSpec = tween(600),
                                initialOffsetX = { it }
                            ) togetherWith slideOutHorizontally(
                                animationSpec = tween(600),
                                targetOffsetX = { -it }
                            )
                                }
                        },
                        popTransitionSpec = {
                            if (initialState is QRCodeScannerScreen || initialState::class == QRCodeScannerScreen::class) {
                                androidx.compose.animation.EnterTransition.None togetherWith
                                        androidx.compose.animation.ExitTransition.None
                            } else {
                                slideInHorizontally(
                                    animationSpec = tween(800),
                                    initialOffsetX = { -it }
                                ) togetherWith slideOutHorizontally(
                                    animationSpec = tween(800),
                                    targetOffsetX = { it })
                            }
                        },*/
                        entryDecorators = listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                        ),
                        entryProvider = { key ->
                            when (key) {
                                is LogInScreen -> NavEntry(key) {
                                    // Pasamos callbacks para manejar la navegación desde la pantalla
                                    LogInScreen(
                                        onLoginSuccess = {
                                            backStack.clear()
                                            backStack.add(MainTabScreen)
                                        }
                                    ) {
                                        backStack.add(SignInScreen)
                                    }
                                    // Nota: Para que los botones funcionen, LogInScreen debería recibir 
                                    // parámetros como: onLoginSuccess = { backStack.clear(); backStack.add(MainTabScreen) }
                                    // y: onCreatePassword = { backStack.add(SignInScreen) }
                                }

                                is SignInScreen -> NavEntry(key) {
                                    SignInScreen {
                                        backStack.clear()
                                        backStack.add(MainTabScreen)
                                    }
                                }

                                is MainTabScreen -> NavEntry(key) {
                                    MainTabScreen() {
                                        backStack.add(ServiceDetailScreen(it))
                                    }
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

                                    val viewModel = hiltViewModel<ServiceDetailVM>()
                                    ServiceDetail(key.serviceId, viewModel)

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
}
