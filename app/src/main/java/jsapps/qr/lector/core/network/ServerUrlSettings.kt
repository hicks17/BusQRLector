package jsapps.qr.lector.core.network

import jsapps.qr.lector.BuildConfig
import jsapps.qr.lector.core.session.SecureStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ServerUrlSettings @Inject constructor(
    private val secureStore: SecureStore,
) {

    val isOverrideAllowed: Boolean = BuildConfig.ALLOW_SERVER_URL_OVERRIDE

    val buildUrl: String = BuildConfig.BASE_URL

    val effectiveUrl: Flow<String> = secureStore.serverUrlOverride.map { override ->
        override?.takeIf { isOverrideAllowed } ?: buildUrl
    }

    /** @return false si la URL no es válida. null o vacío vuelve a la URL de BuildConfig. */
    suspend fun setOverride(raw: String?): Boolean {
        if (!isOverrideAllowed) return false
        if (raw.isNullOrBlank()) {
            secureStore.setServerUrlOverride(null)
            return true
        }
        val url = ServerUrl.parse(raw) ?: return false
        secureStore.setServerUrlOverride(url.toString().takeIf { it != ServerUrl.parse(buildUrl)?.toString() })
        return true
    }
}
