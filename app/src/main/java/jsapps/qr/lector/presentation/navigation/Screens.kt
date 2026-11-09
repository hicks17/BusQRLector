package jsapps.qr.lector.presentation.navigation

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data object LogInScreen : Parcelable

@Parcelize
data object SignInScreen: Parcelable

@Parcelize
data object MainTabScreen : Parcelable // Nueva ruta para el contenedor de Tabs

/** Perfil / Sesión (§4.7); antes "Inicio". */
@Parcelize
data object ProfileScreen : Parcelable

@Parcelize
data object QRReaderScreen : Parcelable

@Parcelize
data class QRCodeScannerScreen(val serviceId: Int) : Parcelable


@Parcelize
data object RegistersScreen : Parcelable

@Parcelize
data object ServicesScreen : Parcelable

@Parcelize
data class ServiceDetailScreen(val tripId: Long) : Parcelable

@Parcelize
data object SettingsScreen : Parcelable

@Parcelize
data object FuelTicketsScreen : Parcelable

@Parcelize
data object DirectoryScreen : Parcelable

/** Asistente de permisos (§4.8 / §6.3): tras el primer login y desde el indicador rojo del GPS. */
@Parcelize
data object PermissionsScreen : Parcelable

/** Notas del viaje (§4.5). */
@Parcelize
data class TripNoteScreen(val tripId: Long) : Parcelable

/** Incidencias del viaje (§4.6). */
@Parcelize
data class TripIncidentScreen(val tripId: Long) : Parcelable
