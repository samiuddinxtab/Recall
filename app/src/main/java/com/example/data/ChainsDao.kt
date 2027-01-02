package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for locally persisted Chains sheets and reactive line graphs.
 */
@Dao
interface ChainsDao {

    @Transaction
    @Query("SELECT * FROM chains_sheets ORDER BY updatedAtMillis DESC")
    fun observeAllSheetsWithLines(): Flow<List<ChainSheetWithLines>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSheet(sheet: ChainSheetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLines(lines: List<ChainLineEntity>)

    @Query("DELETE FROM chains_lines WHERE sheetId = :sheetId")
    suspend fun deleteLinesForSheet(sheetId: String)

    @Query("DELETE FROM chains_sheets WHERE id = :sheetId")
    suspend fun deleteSheetById(sheetId: String)

    @Query("UPDATE chains_sheets SET title = :title, updatedAtMillis = :updatedAtMillis WHERE id = :sheetId")
    suspend fun renameSheet(sheetId: String, title: String, updatedAtMillis: Long)

    @Query("SELECT COUNT(*) FROM chains_sheets")
    suspend fun sheetCount(): Int

    /**
     * Atomically replaces a sheet's metadata and ordered line rows in a single transaction
     * so crashes or rapid edits can never leave orphaned or half-saved line states.
     */
    @Transaction
    suspend fun saveSheetWithLines(sheet: ChainSheetEntity, lines: List<ChainLineEntity>) {
        upsertSheet(sheet)
        deleteLinesForSheet(sheet.id)
        if (lines.isNotEmpty()) {
            upsertLines(lines)
        }
    }
}
