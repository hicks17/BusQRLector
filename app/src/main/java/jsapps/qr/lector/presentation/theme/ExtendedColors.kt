package jsapps.qr.lector.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Roles que M3 no trae: "éxito" (viaje en curso, paradas registradas) y "advertencia" (GPS en cola), con su par oscuro. */
@Immutable
data class ExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    /** Punto azul de "estás aquí" en el mapa: convención de los mapas que el operador ya conoce. */
    val currentPosition: Color,
)

val LightExtendedColors = ExtendedColors(
    success = Color(0xFF2E7D32),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFC8E6C9),
    onSuccessContainer = Color(0xFF0B3D0F),
    warningContainer = Color(0xFFFFE08A),
    onWarningContainer = Color(0xFF3D2E00),
    currentPosition = Color(0xFF1A73E8),
)

val DarkExtendedColors = ExtendedColors(
    success = Color(0xFF81C784),
    onSuccess = Color(0xFF0B3D0F),
    successContainer = Color(0xFF1E5622),
    onSuccessContainer = Color(0xFFC8E6C9),
    warningContainer = Color(0xFF5C4600),
    onWarningContainer = Color(0xFFFFE08A),
    currentPosition = Color(0xFF8AB4F8),
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

@Suppress("UnusedReceiverParameter")
val MaterialTheme.extendedColors: ExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendedColors.current
