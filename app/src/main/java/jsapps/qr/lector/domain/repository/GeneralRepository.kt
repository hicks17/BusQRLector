package jsapps.qr.lector.domain.repository

import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.domain.model.AppVersionStatus
import kotlinx.coroutines.flow.Flow

interface GeneralRepository {

    fun validVersion(): Flow<Resource<AppVersionStatus>>

}
