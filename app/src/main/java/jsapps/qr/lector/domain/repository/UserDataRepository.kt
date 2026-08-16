package jsapps.qr.lector.domain.repository

import jsapps.qr.lector.domain.model.AuthSession
import jsapps.qr.lector.domain.model.UserData

interface UserDataRepository {

    suspend fun getUserData(): UserData

    suspend fun saveSession(session: AuthSession)

    suspend fun updateJwt(jwt: String)

    suspend fun setDarkMode(enabled: Boolean)

    // "Logout": limpia solo los datos de sesión, conserva preferencias (darkMode, etc.)
    suspend fun clearSession()

}
