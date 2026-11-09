package jsapps.qr.lector.feature.catalogs.data

import jsapps.qr.lector.core.database.dao.CatalogDao
import jsapps.qr.lector.core.session.Session
import jsapps.qr.lector.core.session.SessionEndListener
import jsapps.qr.lector.core.session.SessionEndReason
import jsapps.qr.lector.core.session.SessionStartListener
import jsapps.qr.lector.feature.catalogs.domain.CatalogRepository
import javax.inject.Inject

/** APP-OPERADOR-NATIVA.md §4.1: "Tras el login … carga catálogos". Sin red se queda la caché anterior. */
class CatalogRefreshOnLogin @Inject constructor(
    private val catalogRepository: CatalogRepository,
) : SessionStartListener {
    override suspend fun onSessionStarted(session: Session) {
        catalogRepository.refresh()
    }
}

/** Los catálogos de causas y efectos dependen de la empresa: no se heredan a otro operador. */
class CatalogCacheCleaner @Inject constructor(
    private val catalogDao: CatalogDao,
) : SessionEndListener {
    override suspend fun onSessionEnded(reason: SessionEndReason) {
        catalogDao.clear()
    }
}
