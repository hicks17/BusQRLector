package jsapps.qr.lector.feature.catalogs.data

import android.app.Application
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.core.database.AppDatabase
import jsapps.qr.lector.core.session.SessionEndReason
import jsapps.qr.lector.feature.catalogs.data.remote.CatalogsApi
import jsapps.qr.lector.testing.TripFixtures
import jsapps.qr.lector.testing.inMemoryDatabase
import jsapps.qr.lector.testing.jsonResponse
import jsapps.qr.lector.testing.retrofit
import jsapps.qr.lector.testing.testApiCaller
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class CatalogRepositoryImplTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var server: MockWebServer
    private lateinit var db: AppDatabase
    private lateinit var repository: CatalogRepositoryImpl

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
        db = inMemoryDatabase()
        repository = CatalogRepositoryImpl(
            api = server.retrofit().create(CatalogsApi::class.java),
            apiCaller = testApiCaller(scope, tmp.root),
            catalogDao = db.catalogDao(),
        )
    }

    @After
    fun tearDown() {
        db.close()
        scope.cancel()
        runCatching { server.shutdown() }
    }

    private fun test(block: suspend () -> Unit) = runBlocking { withTimeout(20_000) { block() } }

    @Test
    fun `literal catalogs are cached by catalog`() = test {
        server.enqueue(jsonResponse(200, TripFixtures.CATALOGOS_OK))

        assertTrue(repository.refresh() is AppResult.Success)

        assertEquals("/app/catalogos", server.takeRequest().path)
        val catalogs = repository.observeCatalogs().first()
        assertEquals(listOf("trafico"), catalogs.incidentTypes.map { it.key })
        assertEquals("Tráfico pesado", catalogs.incidentTypes.single().name)
        assertEquals(listOf("falla_unidad"), catalogs.incidentCauses.map { it.key })
        assertEquals(listOf("retraso"), catalogs.incidentEffects.map { it.key })
    }

    @Test
    fun `a new download replaces the previous catalogs and keeps the server order`() = test {
        server.enqueue(jsonResponse(200, TripFixtures.CATALOGOS_OK))
        repository.refresh()
        server.enqueue(
            jsonResponse(
                200,
                """{"incidencia_tipos":[{"id":3,"clave":"lluvia","nombre":"Lluvia"},{"id":1,"clave":"trafico","nombre":"Tráfico pesado"}],
                   "incidente_causas":[],"incidente_efectos":[]}""",
            )
        )

        repository.refresh()

        val catalogs = repository.observeCatalogs().first()
        assertEquals(listOf("lluvia", "trafico"), catalogs.incidentTypes.map { it.key })
        assertTrue(catalogs.incidentCauses.isEmpty())
    }

    @Test
    fun `without network the cached catalogs stay`() = test {
        server.enqueue(jsonResponse(200, TripFixtures.CATALOGOS_OK))
        repository.refresh()
        server.shutdown()

        val result = repository.refresh() as AppResult.Failure

        assertEquals(DataError.NoConnection, result.error)
        assertEquals(1, repository.observeCatalogs().first().incidentTypes.size)
    }

    @Test
    fun `closing the session clears the catalogs`() = test {
        server.enqueue(jsonResponse(200, TripFixtures.CATALOGOS_OK))
        repository.refresh()

        CatalogCacheCleaner(db.catalogDao()).onSessionEnded(SessionEndReason.LoggedOut)

        assertTrue(repository.observeCatalogs().first().isEmpty)
    }
}
