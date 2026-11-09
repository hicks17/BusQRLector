package jsapps.qr.lector.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import jsapps.qr.lector.core.database.entity.PendingActionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingActionDao {

    @Insert
    suspend fun insert(action: PendingActionEntity): Long

    @Query("SELECT * FROM pending_actions WHERE operator_id = :operatorId ORDER BY id")
    fun observeForOperator(operatorId: Long): Flow<List<PendingActionEntity>>

    @Query("SELECT COUNT(*) FROM pending_actions WHERE operator_id = :operatorId AND state = 'pending'")
    fun observePendingCount(operatorId: Long): Flow<Int>

    /** La más vieja pendiente, saltando los viajes cuya cabeza falló en esta pasada (FIFO por viaje). */
    @Query(
        """
        SELECT * FROM pending_actions
        WHERE operator_id = :operatorId AND state = 'pending' AND trip_id NOT IN (:blockedTrips)
        ORDER BY id LIMIT 1
        """
    )
    suspend fun nextPending(operatorId: Long, blockedTrips: List<Long>): PendingActionEntity?

    @Query("SELECT MAX(attempts) FROM pending_actions WHERE operator_id = :operatorId AND state = 'pending'")
    suspend fun maxPendingAttempts(operatorId: Long): Int?

    @Query("UPDATE pending_actions SET attempts = attempts + 1, last_error_code = :code, last_error = :message WHERE id = :id")
    suspend fun recordFailure(id: Long, code: String?, message: String?)

    @Query("UPDATE pending_actions SET state = 'rejected', last_error_code = :code, last_error = :message WHERE id = :id")
    suspend fun markRejected(id: Long, code: String?, message: String?)

    @Query(
        """
        UPDATE pending_actions SET state = 'rejected', last_error_code = :code, last_error = NULL
        WHERE operator_id = :operatorId AND state = 'pending' AND created_at < :createdBefore
        """
    )
    suspend fun expireOlderThan(operatorId: Long, createdBefore: Long, code: String): Int

    @Query("DELETE FROM pending_actions WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM pending_actions WHERE id = :id AND state = 'rejected'")
    suspend fun deleteRejected(id: Long)

    @Query("DELETE FROM pending_actions")
    suspend fun clear()
}
