package jsapps.qr.lector.feature.device.data.socket

import android.app.Application
import jsapps.qr.lector.core.commands.RemoteCommand
import jsapps.qr.lector.core.network.NetworkJson
import jsapps.qr.lector.feature.device.domain.CommandAnswer
import jsapps.qr.lector.feature.device.domain.PingFix
import jsapps.qr.lector.feature.device.domain.SocketAnswerResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * El cliente real (`io.socket` 2.x sobre el OkHttp 5 de la app) contra un servidor que habla Engine.IO v4 / Socket.IO v5
 * como el de la API (`socket.js`). Robolectric aporta el org.json real que usa la librería.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SocketIoCommandSocketTest {

    private val server = MockWebServer()
    private val socket = SocketIoCommandSocket(OkHttpClient(), NetworkJson)
    private val fake = FakeSocketIoServer()

    private val answer = CommandAnswer(
        location = PingFix(25.68, -100.31, 8f), battery = 79, gpsActive = true, network = "4g", appVersion = "1.0.0",
    )

    @After
    fun tearDown() {
        socket.disconnect()
        runCatching { server.shutdown() }
    }

    private fun test(block: suspend CoroutineScope.() -> Unit) = runBlocking { withTimeout(20_000) { block() } }

    private fun connect(path: String = "/") {
        server.enqueue(MockResponse().withWebSocketUpgrade(fake))
        server.start()
        socket.connect(server.url(path).toString(), "token-a")
    }

    @Test
    fun `handshake sends the token in auth over websocket and connects`() = test {
        connect()

        assertEquals(SocketState.Connected, socket.state.first { it !is SocketState.Connecting })
        val request = server.takeRequest(5, TimeUnit.SECONDS)!!
        assertTrue(request.path!!, request.path!!.startsWith("/socket.io/?EIO=4&transport=websocket"))
        assertEquals("token-a", JSONObject(fake.connectPayload.poll(5, TimeUnit.SECONDS)!!).getString("token"))
    }

    @Test
    fun `a base url with a path keeps the namespace at root and moves the path`() = test {
        connect(path = "/gt/")

        assertEquals(SocketState.Connected, socket.state.first { it !is SocketState.Connecting })
        assertTrue(server.takeRequest(5, TimeUnit.SECONDS)!!.path!!.startsWith("/gt/socket.io/?EIO=4"))
    }

    @Test
    fun `comando events arrive as remote commands`() = test {
        connect()
        socket.state.first { it == SocketState.Connected }
        // UNDISPATCHED: queda suscrito antes de que el servidor mande el evento.
        val received = async(start = CoroutineStart.UNDISPATCHED) { socket.commands.first() }

        fake.send("""42["comando",{"id":42,"tipo":"ping","creado":"2026-11-04T10:18:44"}]""")

        assertEquals(RemoteCommand(42, "ping"), received.await())
    }

    @Test
    fun `the answer goes as comando_respuesta and the ack decides the result`() = test {
        fake.ackFor = { """{"ok":true,"comando_id":42,"segundos_respuesta":1.2}""" }
        connect()
        socket.state.first { it == SocketState.Connected }

        assertEquals(SocketAnswerResult.ACCEPTED, socket.answer(42, answer))

        val (event, payload) = fake.events.poll(5, TimeUnit.SECONDS)!!
        assertEquals("comando_respuesta", event)
        assertEquals(42, payload.getInt("comando_id"))
        assertEquals(25.68, payload.getDouble("lat"), 0.0)
        assertEquals("4g", payload.getString("red"))
    }

    @Test
    fun `an expired command in the ack is UNAVAILABLE`() = test {
        fake.ackFor = { """{"message":"El comando no existe, ya fue respondido o expiró","codigo":"COMANDO_NO_DISPONIBLE"}""" }
        connect()
        socket.state.first { it == SocketState.Connected }

        assertEquals(SocketAnswerResult.UNAVAILABLE, socket.answer(42, answer))
    }

    @Test
    fun `Sesion invalida from the middleware is a session rejection`() = test {
        fake.rejectWith = "Sesión inválida"
        connect()

        assertEquals(
            SocketState.Failed(SocketFailure.SESSION_REJECTED),
            socket.state.first { it is SocketState.Failed },
        )
    }

    @Test
    fun `a temporary validation error is a server error`() = test {
        fake.rejectWith = "No se pudo validar la sesión"
        connect()

        assertEquals(SocketState.Failed(SocketFailure.SERVER_ERROR), socket.state.first { it is SocketState.Failed })
    }

    @Test
    fun `an unreachable server is a lost connection and answers fall back to HTTP`() = test {
        server.start()
        val url = server.url("/").toString()
        server.shutdown()

        socket.connect(url, "token-a")

        assertEquals(SocketState.Failed(SocketFailure.CONNECTION_LOST), socket.state.first { it is SocketState.Failed })
        assertNull(socket.answer(42, answer))
    }

    @Test
    fun `a disconnect from the server is reported`() = test {
        connect()
        socket.state.first { it == SocketState.Connected }

        fake.send("41")

        assertEquals(SocketState.Failed(SocketFailure.CONNECTION_LOST), socket.state.first { it is SocketState.Failed })
    }

    @Test
    fun `a dropped connection is reported`() = test {
        connect()
        socket.state.first { it == SocketState.Connected }

        // Servidor caído: MockWebServer cierra los sockets sin frame de cierre.
        server.shutdown()

        assertEquals(SocketState.Failed(SocketFailure.CONNECTION_LOST), socket.state.first { it is SocketState.Failed })
    }

    /** Lado servidor mínimo de Engine.IO v4 + Socket.IO v5 sobre websocket. */
    private class FakeSocketIoServer : WebSocketListener() {
        @Volatile private var webSocket: WebSocket? = null

        @Volatile var rejectWith: String? = null

        @Volatile var ackFor: (JSONObject) -> String = { """{"ok":true}""" }

        val connectPayload = LinkedBlockingQueue<String>()
        val events = LinkedBlockingQueue<Pair<String, JSONObject>>()

        fun send(text: String) {
            webSocket!!.send(text)
        }

        override fun onOpen(webSocket: WebSocket, response: Response) {
            this.webSocket = webSocket
            webSocket.send("""0{"sid":"eio-1","upgrades":[],"pingInterval":25000,"pingTimeout":20000,"maxPayload":1000000}""")
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            when {
                text.startsWith("40") -> {
                    connectPayload += text.removePrefix("40")
                    val reason = rejectWith
                    if (reason == null) {
                        webSocket.send("""40{"sid":"sio-1"}""")
                    } else {
                        webSocket.send("44" + JSONObject().put("message", reason))
                    }
                }
                text.startsWith("42") -> {
                    val body = text.removePrefix("42")
                    val ackId = body.takeWhile(Char::isDigit)
                    val array = JSONArray(body.removePrefix(ackId))
                    val payload = array.getJSONObject(1)
                    events += array.getString(0) to payload
                    if (ackId.isNotEmpty()) webSocket.send("43$ackId[${ackFor(payload)}]")
                }
            }
        }
    }
}
