package jsapps.qr.lector.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import jsapps.qr.lector.core.database.entity.StopEntity
import jsapps.qr.lector.core.database.entity.TripEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TripDaoTest {

    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).build()
    }

    @After
    fun tearDown() = db.close()

    private fun trip(id: Long, date: String) = TripEntity(
        id = id, date = date, statusKey = "en_curso", statusName = "En curso", unconfirmed = false,
        routeId = 1, routeName = "Ruta", clientName = null, type = null, unitId = null, unitName = null, plates = null,
        scheduledStart = "${date}T07:00:00", scheduledEnd = null, confirmedAt = null, routeStartedAt = null,
        startedAt = null, finishedAt = null, reportedPassengers = null, traveledKm = null, plannedKm = null,
        plannedDurationMinutes = null, routeJson = null, fetchedAt = 1L,
    )

    private fun stop(tripId: Long, id: Long, arrivedAt: String? = null) = StopEntity(
        tripId = tripId, id = id, order = id.toInt(), name = null, reference = null, lat = 25.0, lng = -100.0,
        estimatedTime = null, arrivedAt = arrivedAt,
    )

    @Test
    fun replaceDayKeepsServerOrderAndSharedStopIds() = runTest {
        val dao = db.tripDao()
        // Dos viajes del mismo trazo: la parada 31 existe en ambos con distinta llegada.
        dao.replaceDay("2026-11-04", 10L, listOf(trip(2, "2026-11-04"), trip(1, "2026-11-04")),
            listOf(stop(2, 31), stop(1, 31, arrivedAt = "2026-11-04T07:10:00")))

        val day = dao.observeDay("2026-11-04").first()
        assertEquals(listOf(2L, 1L), day.map { it.trip.id })
        assertEquals("2026-11-04T07:10:00", day.single { it.trip.id == 1L }.stops.single().arrivedAt)
        assertNull(day.single { it.trip.id == 2L }.stops.single().arrivedAt)
        assertEquals(10L, dao.observeFetchedAt("2026-11-04").first())
    }

    @Test
    fun tripsNoLongerInAnyDayAreDeletedWithTheirStops() = runTest {
        val dao = db.tripDao()
        dao.replaceDay("2026-11-04", 10L, listOf(trip(1, "2026-11-04")), listOf(stop(1, 31)))

        dao.replaceDay("2026-11-04", 20L, emptyList(), emptyList())

        assertNull(dao.observeTrip(1).first())
        assertEquals(20L, dao.observeFetchedAt("2026-11-04").first())
    }
}
