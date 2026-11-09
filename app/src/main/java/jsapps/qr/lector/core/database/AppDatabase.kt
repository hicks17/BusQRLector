package jsapps.qr.lector.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import jsapps.qr.lector.core.database.dao.CatalogDao
import jsapps.qr.lector.core.database.dao.LocationPointDao
import jsapps.qr.lector.core.database.dao.PendingActionDao
import jsapps.qr.lector.core.database.dao.TripDao
import jsapps.qr.lector.core.database.entity.CatalogEntity
import jsapps.qr.lector.core.database.entity.DayFetchEntity
import jsapps.qr.lector.core.database.entity.DayTripEntity
import jsapps.qr.lector.core.database.entity.LocationPointEntity
import jsapps.qr.lector.core.database.entity.PendingActionEntity
import jsapps.qr.lector.core.database.entity.StopEntity
import jsapps.qr.lector.core.database.entity.TripEntity
import jsapps.qr.lector.core.database.entity.TripOdometerEntity

/**
 * v1–v2: tabla heredada `userData` (sesión de prueba con el jwt en claro), se descarta.
 * v3: caché de viajes y catálogos. A partir de aquí cada cambio lleva su Migration: las colas no se pueden perder con
 * una migración destructiva.
 * v4: cola `pending_actions` (solo agrega una tabla: AutoMigration).
 * v5: cola `location_points` y `trip_odometers` (AutoMigration).
 */
@Database(
    entities = [
        TripEntity::class,
        StopEntity::class,
        DayTripEntity::class,
        DayFetchEntity::class,
        CatalogEntity::class,
        PendingActionEntity::class,
        LocationPointEntity::class,
        TripOdometerEntity::class,
    ],
    version = AppDatabase.VERSION,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
    ],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao
    abstract fun catalogDao(): CatalogDao
    abstract fun pendingActionDao(): PendingActionDao
    abstract fun locationPointDao(): LocationPointDao

    companion object {
        const val VERSION = 5
        const val NAME = "app_db"
    }
}
