package jsapps.qr.lector.core.database

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.int
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lo mismo que hace MigrationTestHelper (que en Robolectric no encuentra los esquemas en assets): crea la base con el SQL
 * exacto del esquema exportado anterior y la abre con la versión actual de Room, que migra y valida el resultado.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class AppDatabaseMigrationTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun schema(version: Int): JsonObject {
        val path = "jsapps.qr.lector.core.database.AppDatabase/$version.json"
        val text = requireNotNull(javaClass.classLoader?.getResource(path)) { "Falta el esquema $path" }.readText()
        return Json.parseToJsonElement(text).jsonObject["database"]!!.jsonObject
    }

    private fun createDatabase(file: java.io.File, version: Int): SQLiteDatabase {
        val database = schema(version)
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        database["entities"]!!.jsonArray.forEach { entity ->
            val table = entity.jsonObject["tableName"]!!.jsonPrimitive.content
            db.execSQL(entity.jsonObject["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
            entity.jsonObject["indices"]?.jsonArray?.forEach { index ->
                db.execSQL(index.jsonObject["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
            }
        }
        database["setupQueries"]!!.jsonArray.forEach { db.execSQL(it.jsonPrimitive.content) }
        db.version = database["version"]!!.jsonPrimitive.int
        return db
    }

    @Test
    fun `3 to 4 keeps the trip cache and adds an empty queue`() = runBlocking {
        val file = tmp.newFile("app-migration.db").also { it.delete() }
        createDatabase(file, version = 3).use { db ->
            db.execSQL(
                "INSERT INTO trips (id, date, status_key, status_name, unconfirmed, fetched_at) " +
                    "VALUES (252, '2026-11-04', 'programado', 'Programado', 0, 1)"
            )
            db.execSQL("INSERT INTO day_trips (query_date, trip_id, position) VALUES ('2026-11-04', 252, 0)")
            db.execSQL("INSERT INTO day_fetches (query_date, fetched_at) VALUES ('2026-11-04', 1)")
        }

        val migrated = Room.databaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java, file.absolutePath)
            .build()
        try {
            // Abrir la base dispara la AutoMigration 3→4 y la validación del esquema de Room.
            assertEquals(listOf(252L), migrated.tripDao().observeDay("2026-11-04").first().map { it.trip.id })
            assertTrue(migrated.pendingActionDao().observeForOperator(1).first().isEmpty())
            assertEquals(AppDatabase.VERSION, migrated.openHelper.readableDatabase.version)
        } finally {
            migrated.close()
        }
    }

    @Test
    fun `4 to 5 keeps pending actions and adds the location queues`() = runBlocking {
        val file = tmp.newFile("app-migration-4.db").also { it.delete() }
        createDatabase(file, version = 4).use { db ->
            db.execSQL(
                "INSERT INTO pending_actions (operator_id, trip_id, type, body_json, event_at, state, attempts, created_at) " +
                    "VALUES (1, 252, 'confirmar', '{\"fecha\":\"2026-11-04T10:05:00-06:00\"}', 1, 'pending', 0, 1)"
            )
        }

        val migrated = Room.databaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java, file.absolutePath)
            .build()
        try {
            assertEquals(1, migrated.pendingActionDao().observeForOperator(1).first().size)
            assertEquals(0, migrated.locationPointDao().observeCount(1).first())
            assertEquals(AppDatabase.VERSION, migrated.openHelper.readableDatabase.version)
        } finally {
            migrated.close()
        }
    }
}
