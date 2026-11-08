package jsapps.qr.lector.data.repository

import jsapps.qr.lector.data.UserDataDao
import jsapps.qr.lector.data.mapper.toDomain
import jsapps.qr.lector.domain.model.AuthSession
import jsapps.qr.lector.domain.model.UserData
import jsapps.qr.lector.domain.repository.UserDataRepository
import javax.inject.Inject

class UserDataRepositoryImpl @Inject constructor(
    private val userDataDao: UserDataDao
) : UserDataRepository {

    override suspend fun getUserData(): UserData {
        return userDataDao.getUserData()?.toDomain() ?: UserData()
    }

    override suspend fun saveSession(session: AuthSession) {
        userDataDao.saveSession(
            userId = session.userId,
            driverId = session.driverId,
            unitId = session.unitId,
            name = session.userName,
            jwt = session.token,
            clientId = session.clientId,
            clientName = session.clientName
        )
    }

    override suspend fun updateJwt(jwt: String) {
        userDataDao.updateJwt(jwt)
    }

    override suspend fun saveDriverProfile(driverData: UserData) {
        val driverId = driverData.driverId ?: return
        userDataDao.saveDriverProfile(
            driverId = driverId,
            name = driverData.name.orEmpty(),
            unitId = driverData.unitId,
            clientId = driverData.clientId,
            clientName = driverData.clientName,
            avatarUrl = driverData.avatarUrl,
            companyUrl = driverData.companyUrl
        )
    }

    override suspend fun setDarkMode(enabled: Boolean) {
        userDataDao.updateDarkMode(enabled)
    }

    override suspend fun clearSession() {
        userDataDao.clearSession()
    }
}
