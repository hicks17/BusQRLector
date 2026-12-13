package jsapps.qr.lector.core.ui

import jsapps.qr.lector.R
import jsapps.qr.lector.core.common.DataError

/** El `message` del servidor siempre tiene prioridad: ya viene redactado para el operador. */
fun DataError.toUiText(): UiText = when (this) {
    DataError.NoConnection -> UiText.Resource(R.string.error_no_connection)
    DataError.Timeout -> UiText.Resource(R.string.error_timeout)
    is DataError.Server -> message?.let(UiText::Dynamic) ?: UiText.Resource(
        if (httpStatus >= 500) R.string.error_server else R.string.error_unexpected
    )
    DataError.InvalidResponse -> UiText.Resource(R.string.error_invalid_response)
    DataError.Storage -> UiText.Resource(R.string.error_storage)
    DataError.Unexpected -> UiText.Resource(R.string.error_unexpected)
}
