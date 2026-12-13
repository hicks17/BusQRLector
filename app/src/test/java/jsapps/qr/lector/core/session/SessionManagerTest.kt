package jsapps.qr.lector.core.session

import jsapps.qr.lector.testing.RecordingSessionEndListener
import jsapps.qr.lector.testing.testSecureStore
import jsapps.qr.lector.testing.testSession
import jsapps.qr.lector.testing.testSessionManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SessionManagerTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun `expired session clears token, keeps device id and exposes the server message`() = runTest {
        val store = testSecureStore(backgroundScope, tmp.root)
        val listener = RecordingSessionEndListener()
        val manager = testSessionManager(store, backgroundScope, listener)
        val deviceId = store.deviceId()
        manager.start(testSession("token-a"))

        manager.end(SessionEndReason.Expired("La sesión fue cerrada"), expectedToken = "token-a")

        assertNull(store.currentSession())
        assertEquals(deviceId, store.deviceId())
        assertEquals(SessionStatus.Inactive("La sesión fue cerrada"), manager.status.first { it is SessionStatus.Inactive })
        assertEquals(listOf<SessionEndReason>(SessionEndReason.Expired("La sesión fue cerrada")), listener.reasons)
    }

    @Test
    fun `a 401 from a request made with an older token does not close the new session`() = runTest {
        val store = testSecureStore(backgroundScope, tmp.root)
        val listener = RecordingSessionEndListener()
        val manager = testSessionManager(store, backgroundScope, listener)
        manager.start(testSession("token-nuevo"))

        manager.end(SessionEndReason.Expired("x"), expectedToken = "token-viejo")

        assertNotNull(store.currentSession())
        assertTrue(listener.reasons.isEmpty())
    }

    @Test
    fun `ending twice runs the listeners once`() = runTest {
        val store = testSecureStore(backgroundScope, tmp.root)
        val listener = RecordingSessionEndListener()
        val manager = testSessionManager(store, backgroundScope, listener)
        manager.start(testSession())

        manager.end(SessionEndReason.LoggedOut)
        manager.end(SessionEndReason.LoggedOut)

        assertEquals(1, listener.reasons.size)
        assertEquals(SessionStatus.Inactive(null), manager.status.first { it is SessionStatus.Inactive })
    }

    @Test
    fun `a new login clears the previous expiration notice`() = runTest {
        val store = testSecureStore(backgroundScope, tmp.root)
        val manager = testSessionManager(store, backgroundScope)
        manager.start(testSession())
        manager.end(SessionEndReason.Expired("Tu sesión expiró"))

        manager.start(testSession("token-b"))

        val active = manager.status.first { it is SessionStatus.Active } as SessionStatus.Active
        assertEquals("MTY-OP01", active.operator.employeeNumber)
    }

    @Test
    fun `device id is generated once and survives logout`() = runTest {
        val store = testSecureStore(backgroundScope, tmp.root)
        val first = store.deviceId()
        store.saveSession(testSession())
        store.clearSession()
        assertEquals(first, store.deviceId())
        assertEquals(36, first.length)
    }
}
