package jsapps.qr.lector.feature.auth.domain

import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.session.Operator

interface AuthRepository {

    /**
     * [companyId] solo se manda después de que el servidor respondió `EMPRESA_REQUERIDA`.
     * El PIN no se guarda en ningún lado.
     */
    suspend fun login(employeeNumber: String, pin: String, companyId: Long? = null): AppResult<Operator>

    /** Cierra la sesión local aunque el servidor no responda (sin red, timeout). */
    suspend fun logout()

    suspend fun fetchProfile(): AppResult<OperatorProfile>
}
