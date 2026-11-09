package jsapps.qr.lector.testing

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import jsapps.qr.lector.core.database.AppDatabase
import jsapps.qr.lector.core.network.ApiCaller
import jsapps.qr.lector.core.network.AuthInterceptor
import jsapps.qr.lector.core.network.NetworkJson
import kotlinx.coroutines.CoroutineScope
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit

fun inMemoryDatabase(): AppDatabase =
    Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()

fun MockWebServer.retrofit(tokenProvider: (() -> String?)? = null): Retrofit = Retrofit.Builder()
    .baseUrl(url("/"))
    .client(
        OkHttpClient.Builder()
            .apply { tokenProvider?.let { addInterceptor(AuthInterceptor(it)) } }
            .callTimeout(5, TimeUnit.SECONDS)
            .build()
    )
    .addConverterFactory(NetworkJson.asConverterFactory("application/json".toMediaType()))
    .build()

fun testApiCaller(scope: CoroutineScope, dir: File) = TestEnvironment(scope, dir).apiCaller

/** Almacén, sesión y ApiCaller reales sobre un archivo temporal, como los arma Hilt. */
class TestEnvironment(scope: CoroutineScope, dir: File) {
    val secureStore = testSecureStore(scope, dir)
    val endListener = RecordingSessionEndListener()
    val sessionManager = testSessionManager(secureStore, scope, endListener)
    val apiCaller = ApiCaller(sessionManager, NetworkJson)

    suspend fun login(token: String = "token-a", operatorId: Long = 1, maxBatchSize: Int = 500) {
        val session = testSession(token)
        sessionManager.start(
            session.copy(
                operator = session.operator.copy(id = operatorId),
                config = session.config.copy(maxBatchSize = maxBatchSize),
            )
        )
    }
}

fun jsonResponse(code: Int, body: String): MockResponse =
    MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body)

/** Reloj que la prueba puede adelantar (p. ej. para cruzar días). */
class MutableClock(var instant: Instant, private val zone: ZoneId = ZoneOffset.UTC) : Clock() {
    override fun getZone(): ZoneId = zone
    override fun withZone(zone: ZoneId): Clock = MutableClock(instant, zone)
    override fun instant(): Instant = instant
}
