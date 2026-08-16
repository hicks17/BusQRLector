package jsapps.qr.lector.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import jsapps.qr.lector.data.UserDataDao
import jsapps.qr.lector.data.entities.UserDataEntity

@Database(entities = [UserDataEntity::class ], version = 1, exportSchema = false)
abstract class PreferencesDatabase : RoomDatabase() {
    abstract fun userDataDao(): UserDataDao

}