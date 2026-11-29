package jsapps.qr.lector.feature.auth.data

import jsapps.qr.lector.core.common.ApiErrorCode
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.core.device.DeviceInfo
import jsapps.qr.lector.core.featureflags.data.FeatureFlagsImpl
import jsapps.qr.lector.core.featureflags.domain.FeatureFlag
import jsapps.qr.lector.core.network.ApiCaller
import jsapps.qr.lector.core.network.AuthInterceptor
import jsapps.qr.lector.core.network.NetworkJson
import jsapps.qr.lector.core.session.CompanyInfo
import jsapps.qr.lector.core.session.SecureStore
import jsapps.qr.lector.core.session.SessionEndReason
import jsapps.qr.lector.core.session.SessionManager
import jsapps.qr.lector.core.session.SessionStatus
import jsapps.qr.lector.feature.auth.data.remote.AuthApi
import jsapps.qr.lector.testing.ApiFixtures
import jsapps.qr.lector.testing.RecordingSessionEndListener
import jsapps.qr.lector.testing.testSecureStore
import jsapps.qr.lector.testing.testSession
import jsapps.qr.lector.testing.testSessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class AuthRepositoryImplTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var server: MockWebServer

    // Despachadores reales: con el tiempo virtual de runTest el timeout de 5 s del logout vencería
    // antes de que MockWebServer conteste.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
    }

    @After
    fun tearDown() {
        scope.cancel()
        runCatching { server.shutdown() }
    }

    private fun test(block: suspend () -> Unit) = runBlocking { withTimeout(15_000) { block() } }

    private var pushToken: String? = FCM_TOKEN

    private class Fixture(
        val repository: AuthRepositoryImpl,
        val store: SecureStore,
        val sessionManager: SessionManager,
        val listener: RecordingSessionEndListener,
    )

    private fun fixture(scope: CoroutineScope): Fixture {
        val store = testSecureStore(scope, tmp.root)
        val listener = RecordingSessionEndListener()
        val sessionManager = testSessionManager(store, scope, listener)
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor { runBlocking { store.currentSession()?.token } })
            .callTimeout(5, TimeUnit.SECONDS)
            .build()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(client)
            .addConverterFactory(NetworkJson.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(AuthApi::class.java)
        val repository = AuthRepositoryImpl(
            api = api,
            apiCaller = ApiCaller(sessionManager, NetworkJson),
            secureStore = store,
            sessionManager = sessionManager,
            deviceInfoProvider = { DeviceInfo(model = "Samsung SM-A145M", osName = "android", osVersion = "14", appVersion = "1.0.0") },
            pushTokenProvider = { pushToken },
        )
        return Fixture(repository, store, sessionManager, listener)
    }

    private fun json(code: Int, body: String) =
        MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body)

    private fun RecordedRequest.jsonBody() = NetworkJson.parseToJsonElement(body.readUtf8()).jsonObject

    @Test
    fun `login sends the documented body without token and stores the session`() = test {
        val f = fixture(scope)
        server.enqueue(json(200, ApiFixtures.LOGIN_OK))

        val result = f.repository.login(" mty-op01 ", "1234")

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/app/login", request.path)
        assertNull(request.getHeader("Authorization"))
        val body = request.jsonBody()
        assertEquals("MTY-OP01", body["numero_empleado"]!!.jsonPrimitive.content)
        assertEquals("1234", body["password"]!!.jsonPrimitive.content)
        assertEquals(f.store.deviceId(), body["device_id"]!!.jsonPrimitive.content)
        assertEquals("Samsung SM-A145M", body["modelo"]!!.jsonPrimitive.content)
        assertEquals("android", body["so"]!!.jsonPrimitive.content)
        assertEquals("14", body["so_version"]!!.jsonPrimitive.content)
        assertEquals("1.0.0", body["version_app"]!!.jsonPrimitive.content)
        assertTrue("empresa_id solo tras EMPRESA_REQUERIDA", "empresa_id" !in body)
        assertEquals("el token de FCM para el aviso de viaje no confirmado", FCM_TOKEN, body["push_token"]!!.jsonPrimitive.content)

        assertTrue(result is AppResult.Success)
        val stored = f.store.currentSession()!!
        assertEquals(ApiFixtures.LOGIN_TOKEN, stored.token)
        assertEquals(3L, stored.deviceRecordId)
        assertTrue(f.sessionManager.status.first { it !is SessionStatus.Loading } is SessionStatus.Active)
    }

    @Test
    fun `EMPRESA_REQUERIDA is returned typed and the retry carries empresa_id`() = test {
        val f = fixture(scope)
        server.enqueue(json(409, ApiFixtures.EMPRESA_REQUERIDA))
        server.enqueue(json(200, ApiFixtures.LOGIN_OK))

        val first = f.repository.login("ALI-OP1", "1234") as AppResult.Failure
        val error = first.error as DataError.Server
        assertEquals(ApiErrorCode.COMPANY_REQUIRED, error.code)
        assertEquals("El número de empleado existe en varias empresas; manda empresa_id", error.message)
        assertNull(f.store.currentSession())

        val second = f.repository.login("ALI-OP1", "1234", companyId = 2)
        server.takeRequest()
        assertEquals(2L, server.takeRequest().jsonBody()["empresa_id"]!!.jsonPrimitive.long)
        assertTrue(second is AppResult.Success)
    }

    @Test
    fun `wrong pin keeps the server message and does not touch the session`() = test {
        val f = fixture(scope)
        server.enqueue(json(401, ApiFixtures.CREDENCIALES_INVALIDAS))

        val result = f.repository.login("MTY-OP01", "0000") as AppResult.Failure

        assertEquals("Número de empleado o contraseña incorrectos", (result.error as DataError.Server).message)
        assertTrue(f.listener.reasons.isEmpty())
    }

    @Test
    fun `device id is the same on every login`() = test {
        val f = fixture(scope)
        server.enqueue(json(200, ApiFixtures.LOGIN_OK))
        server.enqueue(json(200, ApiFixtures.LOGIN_OK))

        f.repository.login("MTY-OP01", "1234")
        f.repository.login("MTY-OP01", "1234")

        val firstId = server.takeRequest().jsonBody()["device_id"]!!.jsonPrimitive.content
        val secondId = server.takeRequest().jsonBody()["device_id"]!!.jsonPrimitive.content
        assertEquals(firstId, secondId)
    }

    @Test
    fun `yo sends the bearer token and maps the profile`() = test {
        val f = fixture(scope)
        server.enqueue(json(200, ApiFixtures.LOGIN_OK))
        server.enqueue(json(200, ApiFixtures.YO_OK))
        f.repository.login("MTY-OP01", "1234")

        val profile = (f.repository.fetchProfile() as AppResult.Success).data

        server.takeRequest()
        val request = server.takeRequest()
        assertEquals("/app/yo", request.path)
        assertEquals("Bearer ${ApiFixtures.LOGIN_TOKEN}", request.getHeader("Authorization"))
        assertEquals("MTY-101", profile.unitName)
    }

    @Test
    fun `yo updates the company flags and they go back to the default when the server stops sending them`() = test {
        val f = fixture(scope)
        val flags = FeatureFlagsImpl(f.store)
        val withCompany = ApiFixtures.YO_OK.trim().removeSuffix("}") +
            """, "empresa_info": { "activa": true, "pasajeroQr": false, "directions": true } }"""
        server.enqueue(json(200, ApiFixtures.LOGIN_OK))
        server.enqueue(json(200, withCompany))
        server.enqueue(json(500, "{}"))
        server.enqueue(json(200, ApiFixtures.YO_OK))
        f.repository.login("MTY-OP01", "1234")
        assertTrue(flags.observe(FeatureFlag.PASSENGER_QR).first())

        f.repository.fetchProfile()
        assertEquals(CompanyInfo(active = true, passengerQr = false, directions = true), f.store.company.first())
        assertFalse(flags.observe(FeatureFlag.PASSENGER_QR).first())

        f.repository.fetchProfile()
        assertFalse("una falla conserva el último valor", flags.observe(FeatureFlag.PASSENGER_QR).first())

        f.repository.fetchProfile()
        assertNull(f.store.company.first())
        assertTrue(flags.observe(FeatureFlag.PASSENGER_QR).first())
    }

    @Test
    fun `a late company answer is not saved into another operator's session`() = test {
        val f = fixture(scope)
        f.store.saveSession(testSession())

        f.store.saveCompany(operatorId = 99, company = CompanyInfo(passengerQr = false))

        assertNull(f.store.company.first())
    }

    @Test
    fun `401 SESION_CERRADA anywhere closes the session and goes back to login`() = test {
        val f = fixture(scope)
        server.enqueue(json(200, ApiFixtures.LOGIN_OK))
        server.enqueue(json(401, ApiFixtures.SESION_CERRADA))
        f.repository.login("MTY-OP01", "1234")

        val result = f.repository.fetchProfile()

        assertTrue(result is AppResult.Failure)
        assertNull(f.store.currentSession())
        val message = "La sesión fue cerrada o el acceso a la app está desactivado"
        assertEquals(listOf<SessionEndReason>(SessionEndReason.Expired(message)), f.listener.reasons)
        assertEquals(SessionStatus.Inactive(message), f.sessionManager.status.first { it is SessionStatus.Inactive })
    }

    @Test
    fun `logout revokes on the server and clears the local session`() = test {
        val f = fixture(scope)
        server.enqueue(json(200, ApiFixtures.LOGIN_OK))
        server.enqueue(json(200, ApiFixtures.LOGOUT_OK))
        f.repository.login("MTY-OP01", "1234")

        f.repository.logout()

        server.takeRequest()
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/app/logout", request.path)
        assertEquals("Bearer ${ApiFixtures.LOGIN_TOKEN}", request.getHeader("Authorization"))
        assertNull(f.store.currentSession())
        assertEquals(listOf<SessionEndReason>(SessionEndReason.LoggedOut), f.listener.reasons)
        assertEquals(SessionStatus.Inactive(null), f.sessionManager.status.first { it is SessionStatus.Inactive })
    }

    @Test
    fun `logout without network still clears the local session`() = test {
        val f = fixture(scope)
        server.enqueue(json(200, ApiFixtures.LOGIN_OK))
        f.repository.login("MTY-OP01", "1234")
        server.shutdown()

        f.repository.logout()

        assertNull(f.store.currentSession())
        assertNotNull(f.store.deviceId())
    }

    @Test
    fun `no network on login is a typed error`() = test {
        val f = fixture(scope)
        server.shutdown()

        val result = f.repository.login("MTY-OP01", "1234") as AppResult.Failure

        assertEquals(DataError.NoConnection, result.error)
    }

    @Test
    fun `without a push token the login still goes and omits the field`() = test {
        pushToken = null
        val f = fixture(scope)
        server.enqueue(json(200, ApiFixtures.LOGIN_OK))

        val result = f.repository.login("MTY-OP01", "1234")

        assertTrue("push_token" !in server.takeRequest().jsonBody())
        assertTrue(result is AppResult.Success)
    }

    private companion object {
        const val FCM_TOKEN = "fcm-token-de-prueba"
    }
}
