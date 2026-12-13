package jsapps.qr.lector.work

import jsapps.qr.lector.core.database.dao.LocationPointDao
import jsapps.qr.lector.core.database.dao.PendingActionDao
import jsapps.qr.lector.core.session.Session
import jsapps.qr.lector.core.session.SessionEndListener
import jsapps.qr.lector.core.session.SessionEndReason
import jsapps.qr.lector.core.session.SessionStartListener
import javax.inject.Inject

/** Con un 401 la cola se pausa (queda guardada); al volver a entrar se reanuda. */
class ResumeSyncOnLogin @Inject constructor(
    private val scheduler: SyncScheduler,
) : SessionStartListener {
    override suspend fun onSessionStarted(session: Session) {
        scheduler.ensurePeriodic()
        scheduler.requestSync()
    }
}

/**
 * Logout explícito: las colas se borran (el operador ya fue avisado de lo pendiente). Un 401 no las toca: quedan
 * marcadas con su operador y se envían cuando vuelve a entrar.
 */
class PendingActionsCleaner @Inject constructor(
    private val pendingActionDao: PendingActionDao,
    private val locationPointDao: LocationPointDao,
    private val scheduler: SyncScheduler,
) : SessionEndListener {
    override suspend fun onSessionEnded(reason: SessionEndReason) {
        if (reason != SessionEndReason.LoggedOut) return
        scheduler.cancel()
        pendingActionDao.clear()
        locationPointDao.clear()
        locationPointDao.clearOdometers()
    }
}
