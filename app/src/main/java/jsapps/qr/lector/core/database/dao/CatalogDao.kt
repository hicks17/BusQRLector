package jsapps.qr.lector.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import jsapps.qr.lector.core.database.entity.CatalogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogDao {

    @Query("SELECT * FROM catalogs ORDER BY catalog, position")
    fun observeAll(): Flow<List<CatalogEntity>>

    @Query("DELETE FROM catalogs")
    suspend fun clear()

    @Insert
    suspend fun insertAll(items: List<CatalogEntity>)

    @Transaction
    suspend fun replaceAll(items: List<CatalogEntity>) {
        clear()
        insertAll(items)
    }
}
