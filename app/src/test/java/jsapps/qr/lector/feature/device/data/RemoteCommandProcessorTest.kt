package jsapps.qr.lector.feature.device.data

import jsapps.qr.lector.core.commands.RemoteCommand
import jsapps.qr.lector.core.common.ApiErrorCode
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.feature.device.domain.PingFix
import jsapps.qr.lector.feature.device.domain.SocketAnswerResult
import jsapps.qr.lector.testing.FakeCommandSocket
import jsapps.qr.lector.testing.FakeDeviceReports
import jsapps.qr.lector.testing.FakeDeviceRepository
import jsapps.qr.lector.testing.MutableClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class RemoteCommandProcessorTest {

    private val repository = FakeDeviceRepository()
    private val socket = FakeCommandSocket()
    private var fix: PingFix? = PingFix(25.68, -100.31, 8f)
    private var locationGate: CompletableDeferred<Unit>? = null
    private var tripInProgress = true
    private var locationRequests = 0
    private val ping = RemoteCommand(42, "ping")

    private fun TestScope.processor() = RemoteCommandProcessor(
        repository = repository,
        socket = socket,
        locationProvider = {
            locationRequests++
            locationGate?.await()
            fix
        },
        locationSharing = { tripInProgress },
        reports = FakeDeviceReports(),
        scope = backgroundScope,
        clock = MutableClock(Instant.parse("2026-11-04T16:20:00Z")),
    )

    @Test
    fun `a ping delivered by heartbeat, positions and socket is answered once`() = runTest {
        val processor = processor()
        locationGate = CompletableDeferred()

        processor.submit(listOf(ping))
        processor.submit(listOf(ping))
        processor.submit(listOf(ping))
        locationGate!!.complete(Unit)
        processor.awaitIdle()
        processor.submit(listOf(ping))
        processor.awaitIdle()

        assertEquals(listOf(42L), repository.answers.map { it.first })
    }

    @Test
    fun `the answer carries the fresh location and the device state`() = runTest {
        val processor = processor()

        processor.submit(listOf(ping))
        processor.awaitIdle()

        val answer = repository.answers.single().second
        assertEquals(PingFix(25.68, -100.31, 8f), answer.location)
        assertEquals(79, answer.battery)
        assertEquals("4g", answer.network)
    }

    @Test
    fun `without location it still answers, with lat and lng empty`() = runTest {
        fix = null
        val processor = processor()

        processor.submit(listOf(ping))
        processor.awaitIdle()

        assertNull(repository.answers.single().second.location)
    }

    @Test
    fun `outside a trip it answers without reading the location`() = runTest {
        tripInProgress = false
        val processor = processor()

        processor.submit(listOf(ping))
        processor.awaitIdle()

        assertNull(repository.answers.single().second.location)
        assertEquals(0, locationRequests)
    }

    @Test
    fun `unknown command types are ignored without failing`() = runTest {
        val processor = processor()

        processor.submit(listOf(RemoteCommand(43, "reiniciar"), ping))
        processor.awaitIdle()

        assertEquals(listOf(42L), repository.answers.map { it.first })
    }

    @Test
    fun `with the socket connected the answer goes there and not over HTTP`() = runTest {
        socket.answerResult = SocketAnswerResult.ACCEPTED
        val processor = processor()

        processor.submit(listOf(ping))
        processor.awaitIdle()

        assertEquals(listOf(42L), socket.answers)
        assertTrue(repository.answers.isEmpty())
    }

    @Test
    fun `if the socket has no ack or fails, the answer goes over HTTP`() = runTest {
        socket.answerResult = SocketAnswerResult.FAILED
        val processor = processor()

        processor.submit(listOf(ping))
        processor.awaitIdle()

        assertEquals(listOf(42L), socket.answers)
        assertEquals(listOf(42L), repository.answers.map { it.first })
    }

    @Test
    fun `COMANDO_NO_DISPONIBLE is ignored and never retried`() = runTest {
        repository.answerResults += AppResult.Failure(
            DataError.Server(404, ApiErrorCode.COMMAND_UNAVAILABLE, "COMANDO_NO_DISPONIBLE", "El comando no existe, ya fue respondido o expiró")
        )
        val processor = processor()

        processor.submit(listOf(ping))
        processor.awaitIdle()
        processor.submit(listOf(ping))
        processor.awaitIdle()

        assertEquals(1, repository.answers.size)
    }

    @Test
    fun `without network it answers again when the server delivers it again`() = runTest {
        repository.answerResults += AppResult.Failure(DataError.NoConnection)
        val processor = processor()

        processor.submit(listOf(ping))
        processor.awaitIdle()
        processor.submit(listOf(ping))
        processor.awaitIdle()

        assertEquals(2, repository.answers.size)
    }

    @Test
    fun `GET comandos feeds the same processing`() = runTest {
        repository.commandsResult = AppResult.Success(listOf(ping))
        val processor = processor()

        assertTrue(processor.pollPending())
        processor.awaitIdle()

        assertEquals(listOf(42L), repository.answers.map { it.first })
    }
}
