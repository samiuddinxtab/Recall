package com.example.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.domain.HistoryEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HistoryDatabaseRobolectricTest {

    private lateinit var database: CalculatorDatabase
    private lateinit var repository: HistoryRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, CalculatorDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HistoryRepository(database.historyDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertAndQuery_returnsNewestFirst() = runTest {
        repository.addEntry("1+1", "2", timestampMillis = 1000L)
        repository.addEntry("2+2", "4", timestampMillis = 3000L)
        repository.addEntry("3+3", "6", timestampMillis = 2000L)

        val entries = repository.historyFlow.first()
        assertEquals(listOf("2+2", "3+3", "1+1"), entries.map { it.expression })
    }

    @Test
    fun deleteAndRestore_preservesEntry() = runTest {
        val id = repository.addEntry("10×5", "50", timestampMillis = 5000L)
        repository.deleteEntry(id)
        assertTrue(repository.historyFlow.first().isEmpty())

        repository.restoreEntry(HistoryEntry(id = id, expression = "10×5", result = "50", timestampMillis = 5000L))
        val restored = repository.historyFlow.first()
        assertEquals(1, restored.size)
        assertEquals("50", restored.first().result)
    }

    @Test
    fun pruneOlderThanDays_removesOnlyExpiredEntries() = runTest {
        val dayMillis = 24L * 60L * 60L * 1000L
        val now = 100L * dayMillis
        repository.addEntry("old", "1", timestampMillis = now - 10L * dayMillis)
        repository.addEntry("recent", "2", timestampMillis = now - 2L * dayMillis)

        val deletedCount = repository.pruneOlderThanDays(days = 7, nowMillis = now)
        assertEquals(1, deletedCount)

        val remaining = repository.historyFlow.first()
        assertEquals(1, remaining.size)
        assertEquals("recent", remaining.first().expression)
    }

    @Test
    fun queryLimit_capsReturnedEntriesAt500() = runTest {
        val dao = database.historyDao()
        repeat(510) { idx ->
            dao.insert(HistoryEntity(expression = "$idx+1", result = "${idx + 1}", timestampMillis = idx.toLong()))
        }

        val results = dao.getAllHistory().first()
        assertEquals(HistoryDao.MAX_HISTORY_ENTRIES, results.size)
        assertEquals("509+1", results.first().expression)
    }

    @Test
    fun clearAll_emptiesTable() = runTest {
        repository.addEntry("7×7", "49", timestampMillis = 100L)
        repository.clearAll()
        assertTrue(repository.historyFlow.first().isEmpty())
    }

    @Test
    fun addEntry_trimsSqliteTableAt500Entries() = runTest {
        repeat(505) { idx ->
            repository.addEntry("$idx+2", "${idx + 2}", timestampMillis = idx.toLong())
        }

        val allRemaining = database.historyDao().getAllHistory(limit = 1000).first()
        assertEquals(HistoryDao.MAX_HISTORY_ENTRIES, allRemaining.size)
        assertEquals("504+2", allRemaining.first().expression)
        assertEquals("5+2", allRemaining.last().expression)
    }
}
