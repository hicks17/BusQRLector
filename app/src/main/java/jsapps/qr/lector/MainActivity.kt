package jsapps.qr.lector

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import dagger.hilt.android.AndroidEntryPoint
import jsapps.qr.lector.domain.usecases.session.IsLoggedInUseCase
import jsapps.qr.lector.presentation.navigation.LogInScreen
import jsapps.qr.lector.presentation.navigation.MainTabScreen
import jsapps.qr.lector.presentation.navigation.QRCodeScannerScreen
import jsapps.qr.lector.presentation.navigation.ServiceDetailScreen
import jsapps.qr.lector.presentation.navigation.SignInScreen
import jsapps.qr.lector.presentation.navigation.rootPopTransitionSpec
import jsapps.qr.lector.presentation.navigation.rootTransitionSpec
import jsapps.qr.lector.presentation.screens.scanner.ScannerCameraScreen
import jsapps.qr.lector.presentation.screens.SignInScreen
import jsapps.qr.lector.presentation.theme.BusQRLectorTheme
import jsapps.qr.lector.presentation.screens.login.LogInScreen
import jsapps.qr.lector.presentation.screens.login.LogInScreenVM
import jsapps.qr.lector.presentation.screens.serviceDetail.ServiceDetail
import jsapps.qr.lector.presentation.screens.scanner.ScanViewModel
import jsapps.qr.lector.presentation.screens.serviceDetail.ServiceDetailVM
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var isLoggedInUseCase: IsLoggedInUseCase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val backStack = rememberSaveable(
                saver = listSaver<MutableList<Any>, Any>(
                    save = { it.toList() },
                    restore = { it.toMutableStateList() }
                )
            ) { mutableStateListOf<Any>() }

            // Solo revisamos si hay un jwt guardado localmente (sin validarlo contra el
            // backend) para decidir si saltamos la pantalla de login.
            LaunchedEffect(Unit) {
                if (backStack.isEmpty()) {
                    backStack.add(if (isLoggedInUseCase()) MainTabScreen else LogInScreen)
                }
            }

            BusQRLectorTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    if (backStack.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                        return@Scaffold
                    }
                    NavDisplay(
                        backStack = backStack,
                        onBack = { backStack.removeLastOrNull() },
                        transitionSpec = rootTransitionSpec(),
                        popTransitionSpec = rootPopTransitionSpec(),
                        entryDecorators = listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                        ),
                        entryProvider = { key ->
                            when (key) {
                                is LogInScreen -> NavEntry(key) {
                                    // Pasamos callbacks para manejar la navegación desde la pantalla
                                    val viewModel = hiltViewModel<LogInScreenVM>()
                                    LogInScreen(
                                        viewModel = viewModel,
                                        onLoginSuccess = {
                                            backStack.clear()
                                            backStack.add(MainTabScreen)
                                        }
                                    ) {
                                        backStack.add(SignInScreen)
                                    }
                                }

                                is SignInScreen -> NavEntry(key) {
                                    SignInScreen {
                                        backStack.clear()
                                        backStack.add(MainTabScreen)
                                    }
                                }

                                is MainTabScreen -> NavEntry(key) {
                                    MainTabScreen(
                                        goToDetailScreen = { backStack.add(ServiceDetailScreen(it)) },
                                        onLogout = {
                                            backStack.clear()
                                            backStack.add(LogInScreen)
                                        }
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
