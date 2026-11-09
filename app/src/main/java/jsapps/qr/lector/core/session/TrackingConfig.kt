package jsapps.qr.lector.core.session

/** `config` del login: lo controla el servidor, así que la app nunca debe fijar estos valores en código. */
data class TrackingConfig(
    val maxBatchSize: Int,
    val maxAccuracyMeters: Int,
    val movingIntervalSeconds: Int,
    val stoppedIntervalSeconds: Int,
    val sendIntervalSeconds: Int,
    val heartbeatIntervalSeconds: Int,
)
