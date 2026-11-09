package jsapps.qr.lector.testing

import jsapps.qr.lector.feature.trips.domain.TripSync

class FakeTripSync : TripSync {
    var requests = 0
    var flushes = 0
    override fun requestSync() {
        requests++
    }
    override suspend fun flushNow() {
        flushes++
    }
}
