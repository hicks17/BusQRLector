package jsapps.qr.lector.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import jsapps.qr.lector.data.UserDataDao
import jsapps.qr.lector.data.local.PreferencesDatabase
import jsapps.qr.lector.data.repository.UserDataRepositoryImpl
import jsapps.qr.lector.domain.repository.UserDataRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RoomModule {

    // La tabla userData es de registro único: sembramos la fila id = 1 en cuanto se crea
    // el esquema, para que todas las queries del DAO puedan operar siempre con UPDATE.
    private val seedSingletonRowCallback = object : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            db.execSQL("INSERT INTO userData (id, darkMode) VALUES (1, 0)")
        }
    }

    @Singleton
    @Provides
    fun provideDB(@ApplicationContext context: Context) =
        Room.databaseBuilder(context, PreferencesDatabase::class.java, "app_db")
            .fallbackToDestructiveMigration()
            .addCallback(seedSingletonRowCallback)
            .build()

    @Singleton
    @Provides
    fun provideUserDataDao(db: PreferencesDatabase) = db.userDataDao()

    @Singleton
    @Provides
    fun provideUserDataRepository(userDataDao: UserDataDao): UserDataRepository {
        return UserDataRepositoryImpl(userDataDao)
    }

}