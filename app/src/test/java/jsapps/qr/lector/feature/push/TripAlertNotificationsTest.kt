package jsapps.qr.lector.feature.push

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import jsapps.qr.lector.MainActivity
import jsapps.qr.lector.TripLaunch
import jsapps.qr.lector.feature.push.data.UnconfirmedTripPush
import jsapps.qr.lector.feature.trips.domain.TripDay
import jsapps.qr.lector.feature.trips.domain.TripDomainTest.Companion.trip
import jsapps.qr.lector.feature.trips.domain.TripStatus
import jsapps.qr.lector.testing.FakeTripRepository
import jsapps.qr.lector.testing.TestEnvironment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class TripAlertNotificationsTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val notifications = TripAlertNotifications(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val trips = FakeTripRepository()

    private val push = UnconfirmedTripPush(
        tripId = 252,
        title = "Viaje no confirmado",
        body = "El viaje de la ruta Ruta Norte de las 07:15 no ha sido confirmado, da clic para confirmar",
    )

    @Before
    fun setUp() {
        shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        notifications.createChannel()
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun `the channel has importance 5`() {
        val channel = manager.getNotificationChannel(TripAlertNotifications.CHANNEL_TRIP_UNCONFIRMED)

        assertEquals(NotificationManager.IMPORTANCE_MAX, channel.importance)
        assertEquals(5, channel.importance)
    }

    @Test
    fun `the alert shows the server texts and tapping opens that trip`() {
        notifications.show(push)

        val posted = shadowOf(manager).allNotifications.single()
        assertEquals(TripAlertNotifications.CHANNEL_TRIP_UNCONFIRMED, posted.channelId)
        assertEquals(push.title, posted.extras.getString(NotificationCompat.EXTRA_TITLE))
        assertEquals(push.body, posted.extras.getCharSequence(NotificationCompat.EXTRA_TEXT).toString())
        val intent: Intent = shadowOf(posted.contentIntent).savedIntent
        assertEquals(MainActivity::class.java.name, intent.component!!.className)
        assertEquals(252L, intent.getLongExtra(TripLaunch.EXTRA_TRIP_ID, -1))
    }

    @Test
    fun `a repeated alert for the same trip replaces the previous one`() {
        notifications.show(push)
        notifications.show(push.copy(body = "otra vez"))

        assertEquals(1, shadowOf(manager).allNotifications.size)
    }

    @Test
    fun `with the app open it shows only for a logged in operator and a trip still not confirmed`() = runBlocking {
        val env = TestEnvironment(scope, tmp.root)
        val handler = UnconfirmedTripPushHandler(env.sessionManager, trips, notifications)
        val scheduled = trip(id = 252, status = TripStatus.SCHEDULED)
        trips.put(TripDay(date = scheduled.date, trips = listOf(scheduled), fetchedAt = null))

        assertFalse("sin sesión", handler.handle(push))
        env.login()
        assertTrue(handler.handle(push))

        // Lo confirmó sin red: la acción está en la cola y el estado efectivo ya es confirmado.
        trips.put(TripDay(date = scheduled.date, trips = listOf(scheduled.copy(status = TripStatus.CONFIRMED)), fetchedAt = null))
        assertFalse(handler.handle(push))
    }
}
