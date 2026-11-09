package jsapps.qr.lector.feature.catalogs.data

import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.database.dao.CatalogDao
import jsapps.qr.lector.core.database.dbCall
import jsapps.qr.lector.core.database.entity.CatalogEntity
import jsapps.qr.lector.core.network.ApiCaller
import jsapps.qr.lector.feature.catalogs.data.remote.CatalogsApi
import jsapps.qr.lector.feature.catalogs.data.remote.dto.CatalogItemDto
import jsapps.qr.lector.feature.catalogs.data.remote.dto.CatalogsDto
import jsapps.qr.lector.feature.catalogs.domain.CatalogItem
import jsapps.qr.lector.feature.catalogs.domain.CatalogRepository
import jsapps.qr.lector.feature.catalogs.domain.Catalogs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CatalogRepositoryImpl @Inject constructor(
    private val api: CatalogsApi,
    private val apiCaller: ApiCaller,
    private val catalogDao: CatalogDao,
) : CatalogRepository {

    override fun observeCatalogs(): Flow<Catalogs> = catalogDao.observeAll().map { rows ->
        val byCatalog = rows.groupBy { it.catalog }
        Catalogs(
            incidentTypes = byCatalog[CatalogEntity.INCIDENT_TYPES].toDomain(),
            incidentCauses = byCatalog[CatalogEntity.INCIDENT_CAUSES].toDomain(),
            incidentEffects = byCatalog[CatalogEntity.INCIDENT_EFFECTS].toDomain(),
        )
    }.distinctUntilChanged()

    override suspend fun refresh(): AppResult<Unit> = when (val result = apiCaller.call { api.catalogs() }) {
        is AppResult.Failure -> result
        is AppResult.Success -> dbCall { catalogDao.replaceAll(result.data.toEntities()) }
    }

    private fun List<CatalogEntity>?.toDomain(): List<CatalogItem> =
        orEmpty().sortedBy { it.position }.map { CatalogItem(id = it.id, key = it.key, name = it.name) }

    private fun CatalogsDto.toEntities(): List<CatalogEntity> =
        incidentTypes.toEntities(CatalogEntity.INCIDENT_TYPES) +
            incidentCauses.toEntities(CatalogEntity.INCIDENT_CAUSES) +
            incidentEffects.toEntities(CatalogEntity.INCIDENT_EFFECTS)

    private fun List<CatalogItemDto>.toEntities(catalog: String) = distinctBy { it.id }.mapIndexed { index, item ->
        CatalogEntity(catalog = catalog, id = item.id, key = item.key, name = item.name, position = index)
    }
}
