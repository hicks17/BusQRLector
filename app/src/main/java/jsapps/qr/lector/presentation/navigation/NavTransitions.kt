package jsapps.qr.lector.presentation.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.navigation3.scene.Scene

// Easing "emphasized" de Material 3: más agradable que el crossfade lineal por defecto de NavDisplay.
private val EmphasizedEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
private const val DURATION_MS = 380
private const val QUICK_EXIT_MS = DURATION_MS / 2

private val NoTransform = ContentTransform(EnterTransition.None, ExitTransition.None)

// La cámara del scanner no debe animarse: evita parpadeos de la preview de CameraX.
private val SCANNER_KEY = QRCodeScannerScreen::class.simpleName
private val LOGIN_KEY = LogInScreen::class.simpleName
private val MAIN_TAB_KEY = MainTabScreen::class.simpleName

private fun Any.typeKey() = toString().substringBefore('(')

// Iniciar sesión: la pantalla principal "emerge" (fade + slide sutil desde abajo + escala),
// mientras el login se desvanece rápido detrás en vez de cruzarse con ella.
private fun loginTransition(): ContentTransform = ContentTransform(
    targetContentEnter = fadeIn(tween(DURATION_MS, easing = EmphasizedEasing)) +
        scaleIn(tween(DURATION_MS, easing = EmphasizedEasing), initialScale = 0.94f),
    initialContentExit = fadeOut(tween(QUICK_EXIT_MS))
)

// Cerrar sesión: se siente como si la app se "cerrara" hacia el login, no como un crossfade.
private fun logoutTransition(): ContentTransform = ContentTransform(
    targetContentEnter = fadeIn(
        tween(DURATION_MS, delayMillis = QUICK_EXIT_MS / 2, easing = EmphasizedEasing)
    ),
    initialContentExit = fadeOut(tween(DURATION_MS, easing = EmphasizedEasing)) +
        slideOutVertically(tween(DURATION_MS, easing = EmphasizedEasing)) { it / 6 }
)

// Push genérico (SignIn, detalle de servicio, etc.): deslizamiento horizontal con fade,
// con un leve efecto de paralaje en la pantalla que se va.
private fun forwardPush(): ContentTransform = ContentTransform(
    targetContentEnter = fadeIn(tween(DURATION_MS, easing = EmphasizedEasing)) +
        slideInHorizontally(tween(DURATION_MS, easing = EmphasizedEasing)) { it / 4 },
    initialContentExit = fadeOut(tween(DURATION_MS, easing = EmphasizedEasing)) +
        slideOutHorizontally(tween(DURATION_MS, easing = EmphasizedEasing)) { -it / 8 }
)

private fun backPop(): ContentTransform = ContentTransform(
    targetContentEnter = fadeIn(tween(DURATION_MS, easing = EmphasizedEasing)) +
        slideInHorizontally(tween(DURATION_MS, easing = EmphasizedEasing)) { -it / 8 },
    initialContentExit = fadeOut(tween(DURATION_MS, easing = EmphasizedEasing)) +
        slideOutHorizontally(tween(DURATION_MS, easing = EmphasizedEasing)) { it / 4 }
)

fun <T : Any> rootTransitionSpec(): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform = {
    val from = initialState.key.typeKey()
    val to = targetState.key.typeKey()
    when {
        from == SCANNER_KEY || to == SCANNER_KEY -> NoTransform
        from == LOGIN_KEY && to == MAIN_TAB_KEY -> loginTransition()
        from == MAIN_TAB_KEY && to == LOGIN_KEY -> logoutTransition()
        else -> forwardPush()
    }
}

fun <T : Any> rootPopTransitionSpec(): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform = {
    val from = initialState.key.typeKey()
    val to = targetState.key.typeKey()
    if (from == SCANNER_KEY || to == SCANNER_KEY) NoTransform else backPop()
}
