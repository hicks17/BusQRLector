package jsapps.qr.lector.core.session

sealed interface SessionStatus {
    data object Loading : SessionStatus
    data class Active(val operator: Operator) : SessionStatus

    /** [notice] es el `message` del servidor cuando la sesión se cerró sola (401); null tras un logout normal. */
    data class Inactive(val notice: String?) : SessionStatus
}
