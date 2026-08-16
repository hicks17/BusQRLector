package jsapps.qr.lector.data.repository

import jsapps.qr.lector.BuildConfig
import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.data.remote.GeneralApi
import jsapps.qr.lector.data.remote.safeApiCall
import jsapps.qr.lector.domain.model.AppVersionStatus
import jsapps.qr.lector.domain.repository.GeneralRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class GeneralRepositoryImpl @Inject constructor(
    private val generalApi: GeneralApi
) : GeneralRepository {

    override fun validVersion(): Flow<Resource<AppVersionStatus>> = flow {
        emit(Resource.Loading)
        delay(1000) // Simulando carga
        emit(
            Resource.Success(
                AppVersionStatus(
                    isValid = true,
                    storeUrl = BuildConfig.STORE_URL
                )
            )
        )

        /* 👇 cuando exista el backend, descomenta esto y borra el bloque de arriba:
        emit(
            safeApiCall(
                apiCall = { generalApi.validVersion(BuildConfig.APP_VERSION) },
                mapper = { dto -> AppVersionStatus(isValid = dto.isValid, storeUrl = BuildConfig.STORE_URL) }
            )
        )
        */
    }
}
