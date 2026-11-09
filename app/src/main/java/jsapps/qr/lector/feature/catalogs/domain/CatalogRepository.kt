package jsapps.qr.lector.feature.catalogs.domain

import jsapps.qr.lector.core.common.AppResult
import kotlinx.coroutines.flow.Flow

/** Catálogos de incidencias en caché: se recargan en cada login y al abrir Incidencias si hay red. */
interface CatalogRepository {

    fun observeCatalogs(): Flow<Catalogs>

    suspend fun refresh(): AppResult<Unit>
}
