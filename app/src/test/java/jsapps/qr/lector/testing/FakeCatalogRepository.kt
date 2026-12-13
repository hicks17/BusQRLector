package jsapps.qr.lector.testing

import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.feature.catalogs.domain.CatalogItem
import jsapps.qr.lector.feature.catalogs.domain.CatalogRepository
import jsapps.qr.lector.feature.catalogs.domain.Catalogs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeCatalogRepository(initial: Catalogs = SAMPLE) : CatalogRepository {
    val catalogs = MutableStateFlow(initial)
    var refreshes = 0
        private set
    var nextRefreshResult: AppResult<Unit> = AppResult.Success(Unit)

    override fun observeCatalogs(): Flow<Catalogs> = catalogs

    override suspend fun refresh(): AppResult<Unit> {
        refreshes++
        return nextRefreshResult
    }

    companion object {
        val SAMPLE = Catalogs(
            incidentTypes = listOf(CatalogItem(1, "trafico", "Tráfico pesado")),
            incidentCauses = listOf(CatalogItem(4, "falla_unidad", "Falla de la unidad")),
            incidentEffects = listOf(CatalogItem(2, "retraso", "Retraso")),
        )
    }
}
