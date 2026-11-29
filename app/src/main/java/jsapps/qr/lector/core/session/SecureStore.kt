package jsapps.qr.lector.core.session

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Token, sesión y `device_id` en DataStore cifrado con una llave del Keystore. Nunca en local.properties ni logs. */
@Singleton
class SecureStore @Inject constructor(
    private val dataStore: DataStore<SecureState>,
) {

    private val state: Flow<SecureState> = dataStore.data.catch { error ->
        if (error is IOException) emit(SecureState()) else throw error
    }

    val session: Flow<Session?> = state.map { it.session?.toSession() }.distinctUntilChanged()

    /** Empresa del operador con sesión; null sin sesión o si el servidor no la manda. */
    val company: Flow<CompanyInfo?> = state.map { it.session?.company?.toDomain() }.distinctUntilChanged()

    val serverUrlOverride: Flow<String?> = state.map { it.serverUrlOverride }.distinctUntilChanged()

    val locationDisclosureAccepted: Flow<Boolean> = state.map { it.locationDisclosureAccepted }.distinctUntilChanged()

    val permissionsOnboardingDone: Flow<Boolean> = state.map { it.permissionsOnboardingDone }.distinctUntilChanged()

    suspend fun currentSession(): Session? = session.first()

    suspend fun currentServerUrlOverride(): String? = serverUrlOverride.first()

    /** UUID v4 generado una sola vez por instalación; sobrevive al logout (APP-OPERADOR-NATIVA.md §10). */
    suspend fun deviceId(): String {
        state.first().deviceId?.let { return it }
        return dataStore.updateData { current ->
            if (current.deviceId != null) current else current.copy(deviceId = UUID.randomUUID().toString())
        }.deviceId!!
    }

    suspend fun saveSession(session: Session) {
        dataStore.updateData { it.copy(session = session.toStored()) }
    }

    /** Solo si [operatorId] sigue siendo el de la sesión: una respuesta tardía no se guarda en la de otro operador. */
    suspend fun saveCompany(operatorId: Long, company: CompanyInfo?) {
        dataStore.updateData { current ->
            val session = current.session?.takeIf { it.operatorId == operatorId } ?: return@updateData current
            current.copy(session = session.copy(company = company?.toStored()))
        }
    }

    suspend fun clearSession() {
        dataStore.updateData { it.copy(session = null) }
    }

    suspend fun setLocationDisclosureAccepted() {
        dataStore.updateData { it.copy(locationDisclosureAccepted = true) }
    }

    suspend fun setPermissionsOnboardingDone() {
        dataStore.updateData { it.copy(permissionsOnboardingDone = true) }
    }

    suspend fun setServerUrlOverride(url: String?) {
        dataStore.updateData { it.copy(serverUrlOverride = url) }
    }
}
