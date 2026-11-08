package jsapps.qr.lector.domain.usecases.session

import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.domain.model.UserData
import jsapps.qr.lector.domain.repository.GeneralRepository
import jsapps.qr.lector.domain.repository.UserDataRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

// Obtiene el perfil del chofer para el Home: primero intenta con lo guardado en Room y,
// solo si no existe todavía en local, lo pide a drivers/{id}/data y lo persiste ahí mismo
// para no volver a pegarle a la API en la siguiente apertura de la app.
class GetDriverDataUseCase @Inject constructor(
    private val userDataRepository: UserDataRepository,
    private val generalRepository: GeneralRepository
) {

    operator fun invoke(): Flow<Resource<UserData>> = flow {
        emit(Resource.Loading)

        val local = userDataRepository.getUserData()
        val hasLocalProfile = !local.name.isNullOrBlank() &&
            local.avatarUrl != null &&
            local.companyUrl != null

        if (hasLocalProfile) {
            emit(Resource.Success(local))
            return@flow
        }

        val driverId = local.driverId
        if (driverId == null) {
            emit(Resource.Error("No hay una sesión activa"))
            return@flow
        }

        generalRepository.getDriverData(driverId).collect { resource ->
            when (resource) {
                is Resource.Loading -> Unit
                is Resource.Success -> {
                    userDataRepository.saveDriverProfile(resource.data)
                    emit(Resource.Success(resource.data))
                }
                is Resource.Error -> emit(resource)
            }
        }
    }
}
