package jsapps.qr.lector.data.repository

import jsapps.qr.lector.BuildConfig
import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.data.mapper.toDomain
import jsapps.qr.lector.data.remote.GeneralApi
import jsapps.qr.lector.data.remote.safeApiCall
import jsapps.qr.lector.domain.model.AppVersionStatus
import jsapps.qr.lector.domain.model.UserData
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

    override fun getDriverData(driverId: Int): Flow<Resource<UserData>> = flow {
        emit(Resource.Loading)
        delay(1200) // Simulando carga
        emit(
            Resource.Success(
                UserData(
                    driverId = driverId,
                    name = "Javier López",
                    unitId = 135,
                    clientId = 1,
                    clientName = "TESA SA DE CV",
                    avatarUrl = "https://www.gravatar.com/avatar/205e460b479e2e5b48aec07710c08d50",
                    companyUrl = "https://www.tesa.com"
                )
            )
        )

        /* 👇 cuando exista el backend, descomenta esto y borra el bloque de arriba:
        emit(
            safeApiCall(
                apiCall = { generalApi.getDriverData(driverId) },
                mapper = { it.toDomain() }
            )
        )
        */
    }
}
