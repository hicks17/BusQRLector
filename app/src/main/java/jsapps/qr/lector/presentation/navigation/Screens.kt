package jsapps.qr.lector.presentation.navigation

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data object LogInScreen : Parcelable

@Parcelize
data object SignInScreen: Parcelable

@Parcelize
data object MainTabScreen : Parcelable // Nueva ruta para el contenedor de Tabs

@Parcelize
data object HomeScreen : Parcelable

@Parcelize
data object QRReaderScreen : Parcelable

@Parcelize
data class QRCodeScannerScreen(val serviceId: Int) : Parcelable


@Parcelize
data object RegistersScreen : Parcelable

@Parcelize
data object ServicesScreen : Parcelable

@Parcelize
data class ServiceDetailScreen(val serviceId: Int) : Parcelable

@Parcelize
data object SettingsScreen : Parcelable

@Parcelize
data object FuelTicketsScreen : Parcelable

@Parcelize
data object DirectoryScreen : Parcelable
