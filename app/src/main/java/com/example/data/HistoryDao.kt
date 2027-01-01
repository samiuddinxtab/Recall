package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Data access object for calculation history operations.
 */
@Dao
interface HistoryDao {
    @Query("SELECT * FROM calculation_history ORDER BY timestampMillis DESC, id DESC LIMIT :limit")
    fun getAllHistory(limit: Int = MAX_HISTORY_ENTRIES): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HistoryEntity): Long

    @Query(
        "DELETE FROM calculation_history WHERE id NOT IN " +
            "(SELECT id FROM calculation_history ORDER BY timestampMillis DESC, id DESC LIMIT :limit)"
    )
    suspend fun trimToLimit(limit: Int = MAX_HISTORY_ENTRIES): Int

    @Transaction
    suspend fun insertAndTrim(entry: HistoryEntity, limit: Int = MAX_HISTORY_ENTRIES): Long {
        val rowId = insert(entry)
        trimToLimit(limit)
        return rowId
    }

    @Query("DELETE FROM calculation_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM calculation_history")
    suspend fun deleteAll()

    @Query("DELETE FROM calculation_history WHERE timestampMillis < :cutoffMillis")
    suspend fun deleteOlderThan(cutoffMillis: Long): Int

    companion object {
        const val MAX_HISTORY_ENTRIES = 500
    }
}
