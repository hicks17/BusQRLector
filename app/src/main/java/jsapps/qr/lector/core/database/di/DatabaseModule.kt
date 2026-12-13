package jsapps.qr.lector.core.database.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import jsapps.qr.lector.core.database.AppDatabase
import jsapps.qr.lector.core.database.dao.CatalogDao
import jsapps.qr.lector.core.database.dao.LocationPointDao
import jsapps.qr.lector.core.database.dao.PendingActionDao
import jsapps.qr.lector.core.database.dao.TripDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            // Solo desde las versiones de la tabla heredada userData; de la 3 en adelante, migraciones reales.
            .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2)
            .build()

    @Provides
    fun provideTripDao(db: AppDatabase): TripDao = db.tripDao()

    @Provides
    fun provideCatalogDao(db: AppDatabase): CatalogDao = db.catalogDao()

    @Provides
    fun providePendingActionDao(db: AppDatabase): PendingActionDao = db.pendingActionDao()

    @Provides
    fun provideLocationPointDao(db: AppDatabase): LocationPointDao = db.locationPointDao()
}
