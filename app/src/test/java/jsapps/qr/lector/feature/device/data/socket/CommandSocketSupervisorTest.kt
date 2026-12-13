package jsapps.qr.lector.feature.device.data.socket

import jsapps.qr.lector.core.commands.RemoteCommand
import jsapps.qr.lector.feature.device.data.RemoteCommandProcessor
import jsapps.qr.lector.testing.FakeCommandSocket
import jsapps.qr.lector.testing.FakeDeviceReports
import jsapps.qr.lector.testing.FakeDeviceRepository
import jsapps.qr.lector.testing.MutableClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class CommandSocketSupervisorTest {

    private val socket = FakeCommandSocket()
    private val repository = FakeDeviceRepository()
    private val networkEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    private val forwarded = CopyOnWriteArrayList<RemoteCommand>()
    private var endpoint: SocketEndpoint? = SocketEndpoint("http://10.0.2.2:8020/", "token-a")

    /** Sin jitter: los escalones exactos de 2, 4, 8… s. */
    private val noJitter = object : Random() {
        override fun nextBits(bitCount: Int): Int = 0
        override fun nextDouble(): Double = 0.0
    }

    private fun TestScope.supervisor() = CommandSocketSupervisor(
        socket = socket,
        endpointProvider = { endpoint },
        networkChanges = { networkEvents },
        commandSink = { forwarded += it },
        commandProcessor = RemoteCommandProcessor(
            repository, socket, { null }, { true }, FakeDeviceReports(), backgroundScope,
            MutableClock(Instant.parse("2026-11-04T16:20:00Z")),
        ),
    )

    private fun TestScope.start() = backgroundScope.launch { supervisor().run(noJitter) }.also { runCurrent() }

    private fun fail(reason: SocketFailure = SocketFailure.CONNECTION_LOST) {
        socket.state.value = SocketState.Failed(reason)
    }

    @Test
    fun `connects with the session token and forwards socket commands`() = runTest {
        start()

        assertEquals(listOf("http://10.0.2.2:8020/" to "token-a"), socket.connections)
        socket.state.value = SocketState.Connected
        socket.commands.emit(RemoteCommand(42, "ping"))
        runCurrent()

        assertEquals(listOf(RemoteCommand(42, "ping")), forwarded)
    }

    @Test
    fun `reconnects with exponential backoff and resets it after a good connection`() = runTest {
        start()

        fail()
        runCurrent()
        advanceTimeBy(1_999)
        assertEquals(1, socket.connections.size)
        advanceTimeBy(2)
        assertEquals(2, socket.connections.size)

        fail()
        runCurrent()
        advanceTimeBy(4_001)
        assertEquals(3, socket.connections.size)

        socket.state.value = SocketState.Connected
        runCurrent()
        fail()
        runCurrent()
        advanceTimeBy(2_001)
        assertEquals(4, socket.connections.size)
    }

    @Test
    fun `a network change reconnects at once, connected or waiting`() = runTest {
        start()
        socket.state.value = SocketState.Connected
        runCurrent()

        networkEvents.emit(Unit)
        runCurrent()
        assertEquals(2, socket.connections.size)

        fail()
        runCurrent()
        networkEvents.emit(Unit)
        runCurrent()
        assertEquals(3, socket.connections.size)
    }

    @Test
    fun `Sesion invalida validates the session over HTTP once and stops retrying`() = runTest {
        val job = start()

        fail(SocketFailure.SESSION_REJECTED)
        runCurrent()
        advanceTimeBy(10 * 60_000)

        assertEquals(1, socket.connections.size)
        assertEquals(1, repository.fetchCount)
        assertTrue(job.isCompleted)
    }

    @Test
    fun `a temporary validation error is retried like a network error`() = runTest {
        start()

        fail(SocketFailure.SERVER_ERROR)
        runCurrent()
        advanceTimeBy(2_001)

        assertEquals(2, socket.connections.size)
        assertEquals(0, repository.fetchCount)
    }

    @Test
    fun `without a session it never connects`() = runTest {
        endpoint = null

        val job = start()

        assertTrue(socket.connections.isEmpty())
        assertTrue(job.isCompleted)
    }
}
