package jsapps.qr.lector.feature.device.domain

/** Respuesta a un `ping` (§3.15 y socket `comando_respuesta`). Sin ubicación se omiten lat/lng/precision. */
data class CommandAnswer(
    val location: PingFix?,
    val battery: Int?,
    val gpsActive: Boolean,
    val network: String,
    val appVersion: String,
)

data class PingFix(
    val lat: Double,
    val lng: Double,
    val accuracyMeters: Float?,
)

/** Resultado de contestar por socket, según el ack del servidor. */
enum class SocketAnswerResult {
    ACCEPTED,

    /** COMANDO_NO_DISPONIBLE: ya respondido o expirado (90 s). Se ignora. */
    UNAVAILABLE,

    /** DATOS_INVALIDOS: repetirlo fallaría igual. */
    REJECTED,

    /** ERROR_INTERNO u otra respuesta: se intenta por HTTP. */
    FAILED,
}
