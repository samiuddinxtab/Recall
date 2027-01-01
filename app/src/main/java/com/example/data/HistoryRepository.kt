package com.example.data

import com.example.domain.HistoryEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Repository abstracting calculation history persistence behind [HistoryDao].
 */
class HistoryRepository(private val historyDao: HistoryDao) {

    val historyFlow: Flow<List<HistoryEntry>> = historyDao.getAllHistory()
        .distinctUntilChanged()
        .map { entities -> entities.map { it.toDomain() } }

    suspend fun addEntry(
        expression: String,
        result: String,
        timestampMillis: Long = System.currentTimeMillis()
    ): Long {
        return historyDao.insertAndTrim(
            HistoryEntity(
                expression = expression,
                result = result,
                timestampMillis = timestampMillis
            )
        )
    }

    suspend fun restoreEntry(entry: HistoryEntry) {
        historyDao.insertAndTrim(HistoryEntity.fromDomain(entry))
    }

    suspend fun deleteEntry(id: Long) {
        historyDao.deleteById(id)
    }

    suspend fun clearAll() {
        historyDao.deleteAll()
    }

    suspend fun pruneOlderThanDays(days: Int, nowMillis: Long = System.currentTimeMillis()): Int {
        val cutoffMillis = nowMillis - days.toLong() * MILLIS_PER_DAY
        return historyDao.deleteOlderThan(cutoffMillis)
    }

    private companion object {
        const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L
    }
}
