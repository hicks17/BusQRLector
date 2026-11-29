package jsapps.qr.lector.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Bloque que entra y sale deslizándose cuando [value] deja de ser o vuelve a ser null (p. ej. al cambiar el estatus del
 * viaje), en lugar de aparecer de golpe. Mientras se oculta sigue mostrando el último valor. [topSpacing] va dentro de la
 * animación: con `Arrangement.spacedBy` el hueco saltaría al principio y al final.
 */
@Composable
fun <T : Any> AnimatedPresence(
    value: T?,
    modifier: Modifier = Modifier,
    topSpacing: Dp = 0.dp,
    content: @Composable (T) -> Unit,
) {
    val last = remember { mutableStateOf(value) }
    SideEffect { if (value != null) last.value = value }
    AnimatedVisibility(
        visible = value != null,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier,
    ) {
        (value ?: last.value)?.let { shown ->
            Box(modifier = Modifier.padding(top = topSpacing)) { content(shown) }
        }
    }
}

/** [AnimatedPresence] para bloques sin datos propios. */
@Composable
fun AnimatedSection(
    visible: Boolean,
    modifier: Modifier = Modifier,
    topSpacing: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    AnimatedPresence(value = Unit.takeIf { visible }, modifier = modifier, topSpacing = topSpacing) { content() }
}
