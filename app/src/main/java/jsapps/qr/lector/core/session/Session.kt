package jsapps.qr.lector.core.session

data class Session(
    val token: String,
    val operator: Operator,
    /** `dispositivo_id` del servidor (registro del celular), distinto del `device_id` UUID de la instalación. */
    val deviceRecordId: Long,
    val config: TrackingConfig,
    val expiresIn: String?,
)
