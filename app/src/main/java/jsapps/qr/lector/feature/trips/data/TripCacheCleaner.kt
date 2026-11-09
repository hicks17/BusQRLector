package jsapps.qr.lector.feature.trips.data

import jsapps.qr.lector.core.database.dao.TripDao
import jsapps.qr.lector.core.session.SessionEndListener
import jsapps.qr.lector.core.session.SessionEndReason
import javax.inject.Inject

/** Los viajes en caché son del operador que cerró sesión; el siguiente no debe verlos. */
class TripCacheCleaner @Inject constructor(
    private val tripDao: TripDao,
) : SessionEndListener {
    override suspend fun onSessionEnded(reason: SessionEndReason) {
        tripDao.clearAll()
    }
}
