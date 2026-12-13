package jsapps.qr.lector.domain.repository

import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.domain.model.AppVersionStatus
import jsapps.qr.lector.domain.model.UserData
import kotlinx.coroutines.flow.Flow

interface GeneralRepository {

    fun validVersion(): Flow<Resource<AppVersionStatus>>

    // drivers/{id}/data: perfil del chofer (avatar, unidad, empresa) cuando no está en local.
    fun getDriverData(driverId: Int): Flow<Resource<UserData>>

}
