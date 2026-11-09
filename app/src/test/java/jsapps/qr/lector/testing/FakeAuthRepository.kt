package jsapps.qr.lector.testing

import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.core.session.Operator
import jsapps.qr.lector.feature.auth.domain.AuthRepository
import jsapps.qr.lector.feature.auth.domain.OperatorProfile

class FakeAuthRepository : AuthRepository {
    var logouts = 0
        private set
    var profileResult: AppResult<OperatorProfile> = AppResult.Failure(DataError.NoConnection)

    /** Se llama dentro de logout(), para revisar en qué orden pasan las cosas. */
    var onLogout: () -> Unit = {}

    override suspend fun login(employeeNumber: String, pin: String, companyId: Long?): AppResult<Operator> =
        AppResult.Failure(DataError.Unexpected)

    override suspend fun logout() {
        logouts++
        onLogout()
    }

    override suspend fun fetchProfile(): AppResult<OperatorProfile> = profileResult
}
