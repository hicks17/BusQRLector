package jsapps.qr.lector.testing

import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import jsapps.qr.lector.core.session.EncryptedSecureStateSerializer
import jsapps.qr.lector.core.session.Operator
import jsapps.qr.lector.core.session.SecureState
import jsapps.qr.lector.core.session.SecureStore
import jsapps.qr.lector.core.session.Session
import jsapps.qr.lector.core.session.SessionEndListener
import jsapps.qr.lector.core.session.SessionEndReason
import jsapps.qr.lector.core.session.SessionManager
import jsapps.qr.lector.core.session.SessionStartListener
import jsapps.qr.lector.core.session.TrackingConfig
import kotlinx.coroutines.CoroutineScope
import java.io.File

fun testSecureStore(scope: CoroutineScope, dir: File): SecureStore = SecureStore(
    DataStoreFactory.create(
        serializer = EncryptedSecureStateSerializer(FakeCipher),
        corruptionHandler = ReplaceFileCorruptionHandler { SecureState() },
        scope = scope,
        produceFile = { File(dir, "secure_store_test.bin") },
    )
)

class RecordingSessionEndListener : SessionEndListener {
    val reasons = mutableListOf<SessionEndReason>()
    override suspend fun onSessionEnded(reason: SessionEndReason) {
        reasons += reason
    }
}

fun testSessionManager(
    secureStore: SecureStore,
    scope: CoroutineScope,
    listener: SessionEndListener = RecordingSessionEndListener(),
    startListeners: Set<SessionStartListener> = emptySet(),
) = SessionManager(secureStore, { setOf(listener) }, { startListeners }, scope)

fun testSession(token: String = "token-a") = Session(
    token = token,
    operator = Operator(id = 1, employeeNumber = "MTY-OP01", name = "Juan Pérez López", companyId = 1),
    deviceRecordId = 3,
    config = TrackingConfig(
        maxBatchSize = 500,
        maxAccuracyMeters = 50,
        movingIntervalSeconds = 10,
        stoppedIntervalSeconds = 60,
        sendIntervalSeconds = 15,
        heartbeatIntervalSeconds = 60,
    ),
    expiresIn = "30d",
)
