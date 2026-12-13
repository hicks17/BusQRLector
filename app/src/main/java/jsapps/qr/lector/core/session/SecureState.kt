package jsapps.qr.lector.core.session

import kotlinx.serialization.Serializable

/** Contenido del almacén cifrado. Formato interno de la app (no es un DTO del servidor). */
@Serializable
data class SecureState(
    val deviceId: String? = null,
    val session: StoredSession? = null,
    val serverUrlOverride: String? = null,
    /** Aviso destacado de ubicación aceptado (Google Play exige mostrarlo antes de pedir el permiso). */
    val locationDisclosureAccepted: Boolean = false,
    /** El asistente de permisos ya se mostró tras el primer login (§4.1). */
    val permissionsOnboardingDone: Boolean = false,
)

@Serializable
data class StoredSession(
    val token: String,
    val operatorId: Long,
    val employeeNumber: String,
    val operatorName: String,
    val companyId: Long,
    val deviceRecordId: Long,
    val expiresIn: String? = null,
    val config: StoredTrackingConfig,
    /** Va con la sesión para que no la herede el operador de otra empresa. */
    val company: StoredCompanyInfo? = null,
)

@Serializable
data class StoredCompanyInfo(
    val active: Boolean? = null,
    val passengerQr: Boolean? = null,
    val directions: Boolean? = null,
)

@Serializable
data class StoredTrackingConfig(
    val maxBatchSize: Int,
    val maxAccuracyMeters: Int,
    val movingIntervalSeconds: Int,
    val stoppedIntervalSeconds: Int,
    val sendIntervalSeconds: Int,
    val heartbeatIntervalSeconds: Int,
)

fun StoredCompanyInfo.toDomain() = CompanyInfo(active = active, passengerQr = passengerQr, directions = directions)

fun CompanyInfo.toStored() = StoredCompanyInfo(active = active, passengerQr = passengerQr, directions = directions)

fun StoredSession.toSession() = Session(
    token = token,
    operator = Operator(id = operatorId, employeeNumber = employeeNumber, name = operatorName, companyId = companyId),
    deviceRecordId = deviceRecordId,
    config = TrackingConfig(
        maxBatchSize = config.maxBatchSize,
        maxAccuracyMeters = config.maxAccuracyMeters,
        movingIntervalSeconds = config.movingIntervalSeconds,
        stoppedIntervalSeconds = config.stoppedIntervalSeconds,
        sendIntervalSeconds = config.sendIntervalSeconds,
        heartbeatIntervalSeconds = config.heartbeatIntervalSeconds,
    ),
    expiresIn = expiresIn,
)

fun Session.toStored() = StoredSession(
    token = token,
    operatorId = operator.id,
    employeeNumber = operator.employeeNumber,
    operatorName = operator.name,
    companyId = operator.companyId,
    deviceRecordId = deviceRecordId,
    expiresIn = expiresIn,
    config = StoredTrackingConfig(
        maxBatchSize = config.maxBatchSize,
        maxAccuracyMeters = config.maxAccuracyMeters,
        movingIntervalSeconds = config.movingIntervalSeconds,
        stoppedIntervalSeconds = config.stoppedIntervalSeconds,
        sendIntervalSeconds = config.sendIntervalSeconds,
        heartbeatIntervalSeconds = config.heartbeatIntervalSeconds,
    ),
)
