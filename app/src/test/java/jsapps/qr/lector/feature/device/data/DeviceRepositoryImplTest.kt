package jsapps.qr.lector.feature.device.data

import jsapps.qr.lector.core.commands.RemoteCommand
import jsapps.qr.lector.core.common.ApiErrorCode
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.core.network.NetworkJson
import jsapps.qr.lector.core.session.SessionEndReason
import jsapps.qr.lector.feature.device.data.remote.DeviceApi
import jsapps.qr.lector.feature.device.domain.CommandAnswer
import jsapps.qr.lector.feature.device.domain.HeartbeatReport
import jsapps.qr.lector.feature.device.domain.PingFix
import jsapps.qr.lector.testing.RoutingDispatcher
import jsapps.qr.lector.testing.TestEnvironment
import jsapps.qr.lector.testing.jsonResponse
import jsapps.qr.lector.testing.retrofit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Instant

class DeviceRepositoryImplTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dispatcher = RoutingDispatcher()
    private val server = MockWebServer().apply { dispatcher = this@DeviceRepositoryImplTest.dispatcher }
    private lateinit var env: TestEnvironment
    private lateinit var repository: DeviceRepositoryImpl

    private val report = HeartbeatReport(
        battery = 76, charging = false, gpsActive = true, backgroundLocationAllowed = true, network = "4g",
        appVersion = "1.0.0",
    )

    @After
    fun tearDown() {
        scope.cancel()
        runCatching { server.shutdown() }
    }

    private fun test(block: suspend () -> Unit) = runBlocking {
        server.start()
        env = TestEnvironment(scope, tmp.root)
        env.login(token = "token-a")
        val retrofit = server.retrofit { runBlocking { env.secureStore.currentSession()?.token } }
        repository = DeviceRepositoryImpl(retrofit.create(DeviceApi::class.java), env.apiCaller, NetworkJson)
        withTimeout(15_000) { block() }
    }

    @Test
    fun `heartbeat sends the documented body and reads hora_servidor and comandos`() = test {
        dispatcher.on(
            "POST", "/app/latido",
            jsonResponse(200, """{ "ok": true, "hora_servidor": "2026-11-04T16:20:00.000Z", "comandos": [ { "id": 42, "tipo": "ping", "creado": "2026-11-04T10:18:44" } ] }"""),
        )

        val result = repository.sendHeartbeat(report)

        val ack = (result as AppResult.Success).data
        assertEquals(Instant.parse("2026-11-04T16:20:00Z"), ack.serverTime)
        assertEquals(listOf(RemoteCommand(42, "ping")), ack.commands)
        val call = dispatcher.callsTo("POST", "/app/latido").single()
        assertEquals("Bearer token-a", call.authorization)
        assertEquals(
            """{"bateria":76,"cargando":false,"gps_activo":true,"permiso_segundo_plano":true,"red":"4g","version_app":"1.0.0"}""",
            call.body,
        )
    }

    @Test
    fun `unknown values are omitted, never sent as null, and long texts are cut to the server limits`() = test {
        dispatcher.on("POST", "/app/latido", jsonResponse(200, """{ "ok": true, "hora_servidor": "2026-11-04T16:20:00.000Z", "comandos": [] }"""))

        repository.sendHeartbeat(
            report.copy(battery = null, charging = null, network = "x".repeat(25), appVersion = "1.0.0-dev+" + "a".repeat(40))
        )

        val body = dispatcher.callsTo("POST", "/app/latido").single().body
        assertEquals(
            """{"gps_activo":true,"permiso_segundo_plano":true,"red":"${"x".repeat(20)}","version_app":"${("1.0.0-dev+" + "a".repeat(40)).take(30)}"}""",
            body,
        )
    }

    @Test
    fun `a heartbeat without hora_servidor still delivers its commands`() = test {
        dispatcher.on("POST", "/app/latido", jsonResponse(200, """{ "ok": true, "comandos": [ { "id": 7, "tipo": "ping" } ] }"""))

        val ack = (repository.sendHeartbeat(report) as AppResult.Success).data

        assertNull(ack.serverTime)
        assertEquals(listOf(RemoteCommand(7, "ping")), ack.commands)
    }

    @Test
    fun `GET comandos keeps unknown types and skips malformed entries`() = test {
        dispatcher.on(
            "GET", "/app/comandos",
            jsonResponse(200, """{ "comandos": [ { "id": 42, "tipo": "ping", "creado": "2026-11-04T10:18:44" }, { "id": 43, "tipo": "reiniciar" }, { "id": "x" } ] }"""),
        )

        val result = repository.fetchCommands()

        assertEquals(AppResult.Success(listOf(RemoteCommand(42, "ping"), RemoteCommand(43, "reiniciar"))), result)
    }

    @Test
    fun `the ping answer goes to the command path with location and device state`() = test {
        dispatcher.on("POST", "/app/comandos/42/respuesta", jsonResponse(200, """{ "ok": true, "comando_id": 42, "segundos_respuesta": 3.4 }"""))
        val answer = CommandAnswer(
            location = PingFix(25.68, -100.31, 8f), battery = 79, gpsActive = true, network = "4g", appVersion = "1.0.0",
        )

        assertEquals(AppResult.Success(Unit), repository.answerCommand(42, answer))

        assertEquals(
            """{"comando_id":42,"lat":25.68,"lng":-100.31,"precision":8.0,"bateria":79,"gps_activo":true,"red":"4g","version_app":"1.0.0"}""",
            dispatcher.callsTo("POST", "/app/comandos/42/respuesta").single().body,
        )
    }

    @Test
    fun `without location the answer omits lat and lng`() = test {
        dispatcher.on("POST", "/app/comandos/42/respuesta", jsonResponse(200, """{ "ok": true, "comando_id": 42, "segundos_respuesta": 3.4 }"""))

        repository.answerCommand(42, CommandAnswer(null, battery = null, gpsActive = false, network = "sin_red", appVersion = "1.0.0"))

        assertEquals(
            """{"comando_id":42,"gps_activo":false,"red":"sin_red","version_app":"1.0.0"}""",
            dispatcher.callsTo("POST", "/app/comandos/42/respuesta").single().body,
        )
    }

    @Test
    fun `an expired command maps to COMANDO_NO_DISPONIBLE`() = test {
        dispatcher.on(
            "POST", "/app/comandos/42/respuesta",
            jsonResponse(404, """{ "message": "El comando no existe, ya fue respondido o expiró", "codigo": "COMANDO_NO_DISPONIBLE" }"""),
        )

        val error = (repository.answerCommand(42, CommandAnswer(null, null, true, "4g", "1.0.0")) as AppResult.Failure).error

        assertEquals(ApiErrorCode.COMMAND_UNAVAILABLE, (error as DataError.Server).code)
    }

    @Test
    fun `a 401 on the heartbeat ends the session`() = test {
        dispatcher.on("POST", "/app/latido", jsonResponse(401, """{ "message": "Sesión cerrada", "codigo": "SESION_CERRADA" }"""))

        repository.sendHeartbeat(report)

        assertNull(env.secureStore.currentSession())
        assertTrue(env.endListener.reasons.single() is SessionEndReason.Expired)
    }
}
