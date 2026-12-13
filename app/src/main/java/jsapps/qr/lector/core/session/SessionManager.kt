package jsapps.qr.lector.core.session

import android.util.Log
import jsapps.qr.lector.core.common.ApplicationScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

@Singleton
class SessionManager @Inject constructor(
    private val secureStore: SecureStore,
    // Provider: los listeners usan repositorios que dependen de ApiCaller, que depende de SessionManager.
    private val endListeners: Provider<Set<@JvmSuppressWildcards SessionEndListener>>,
    private val startListeners: Provider<Set<@JvmSuppressWildcards SessionStartListener>>,
    @param:ApplicationScope private val scope: CoroutineScope,
) {

    private val notice = MutableStateFlow<String?>(null)
    private val endMutex = Mutex()

    val status: StateFlow<SessionStatus> = combine(secureStore.session, notice) { session, notice ->
        if (session != null) SessionStatus.Active(session.operator) else SessionStatus.Inactive(notice)
    }.stateIn(scope, SharingStarted.Eagerly, SessionStatus.Loading)

    /** Sin el estado Loading de [status]: emite hasta que el almacén se leyó. */
    val currentOperatorId: Flow<Long?> = secureStore.session.map { it?.operator?.id }.distinctUntilChanged()

    suspend fun currentSession(): Session? = secureStore.currentSession()

    suspend fun start(session: Session) {
        secureStore.saveSession(session)
        notice.value = null
        startListeners.get().forEach { listener ->
            scope.launch {
                try {
                    listener.onSessionStarted(session)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "SessionStartListener falló: ${e::class.simpleName}")
                }
            }
        }
    }

    /**
     * Cierra la sesión local y avisa a los [SessionEndListener]. [expectedToken] evita que la respuesta 401 de
     * una petición vieja cierre una sesión nueva iniciada mientras tanto.
     */
    suspend fun end(reason: SessionEndReason, expectedToken: String? = null) {
        // NonCancellable: quien llama suele ser un ViewModel que se destruye en cuanto la UI vuelve al login;
        // la limpieza (servicio, trabajos, colas) no puede quedar a medias.
        withContext(NonCancellable) {
            endMutex.withLock {
                val current = secureStore.currentSession() ?: return@withLock
                if (expectedToken != null && expectedToken != current.token) return@withLock

                // El aviso va antes de borrar la sesión para que la UI no vea un Inactive(null) intermedio.
                notice.value = (reason as? SessionEndReason.Expired)?.serverMessage
                secureStore.clearSession()
                endListeners.get().forEach { listener -> runListener(listener, reason) }
            }
        }
    }

    private suspend fun runListener(listener: SessionEndListener, reason: SessionEndReason) {
        try {
            listener.onSessionEnded(reason)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "SessionEndListener falló: ${e::class.simpleName}")
        }
    }

    fun clearNotice() {
        notice.value = null
    }

    private companion object {
        const val TAG = "SessionManager"
    }
}
