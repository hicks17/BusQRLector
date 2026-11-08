package jsapps.qr.lector.data

import androidx.room.Dao
import androidx.room.Query
import jsapps.qr.lector.data.entities.UserDataEntity

@Dao
interface UserDataDao {

    @Query("SELECT * FROM userData WHERE id = 1")
    suspend fun getUserData(): UserDataEntity?

    @Query(
        """
        UPDATE userData
        SET userId = :userId, driverId = :driverId, unitId = :unitId, name = :name,
            jwt = :jwt, clientId = :clientId, clientName = :clientName
        WHERE id = 1
        """
    )
    suspend fun saveSession(
        userId: Int,
        driverId: Int,
        unitId: Int?,
        name: String,
        jwt: String,
        clientId: Int?,
        clientName: String?
    )

    @Query("UPDATE userData SET jwt = :jwt WHERE id = 1")
    suspend fun updateJwt(jwt: String)

    // Perfil extendido del chofer (avatar, logo de la empresa, etc.) obtenido de
    // drivers/{id}/data cuando no existe (o está incompleto) en local.
    @Query(
        """
        UPDATE userData
        SET driverId = :driverId, name = :name, unitId = :unitId, clientId = :clientId,
            clientName = :clientName, avatarUrl = :avatarUrl, companyUrl = :companyUrl
        WHERE id = 1
        """
    )
    suspend fun saveDriverProfile(
        driverId: Int,
        name: String,
        unitId: Int?,
        clientId: Int?,
        clientName: String?,
        avatarUrl: String?,
        companyUrl: String?
    )

    @Query("UPDATE userData SET darkMode = :darkMode WHERE id = 1")
    suspend fun updateDarkMode(darkMode: Boolean)

    // "Logout": limpia solo los datos de sesión, conserva id y preferencias (darkMode, etc.)
    @Query(
        """
        UPDATE userData
        SET userId = NULL, driverId = NULL, unitId = NULL, name = NULL,
            jwt = NULL, clientId = NULL, clientName = NULL
        WHERE id = 1
        """
    )
    suspend fun clearSession()

}