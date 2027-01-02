package com.example.data

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.domain.ChainLine
import com.example.domain.ChainRoundingMode
import com.example.domain.ChainSheet
import com.example.domain.ExprToken
import com.example.domain.NumberFormatter.CHAR_PLUS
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
class ChainsDatabaseRobolectricTest {

    private lateinit var database: CalculatorDatabase
    private lateinit var chainsRepository: ChainsRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, CalculatorDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        chainsRepository = ChainsRepository(database.chainsDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun saveRenameAndOrderSheets_persistsAtomicallyWithTokenRoundTrip() = runTest {
        val line1 = ChainLine(
            id = "l1",
            position = 0,
            label = "Base",
            tokens = listOf(
                ExprToken.NumberLiteral(id = "t1", rawDigits = "10"),
                ExprToken.Operator(id = "t2", symbol = CHAR_PLUS),
                ExprToken.NumberLiteral(id = "t3", rawDigits = "5")
            ),
            roundingMode = ChainRoundingMode.DECIMALS_2
        )
        val line2 = ChainLine(
            id = "l2",
            position = 1,
            label = "Total",
            tokens = listOf(
                ExprToken.LineRef(id = "t4", sourceLineId = "l1"),
                ExprToken.Operator(id = "t5", symbol = CHAR_PLUS),
                ExprToken.NumberLiteral(id = "t6", rawDigits = "100")
            )
        )
        val older = ChainSheet(id = "s1", title = "Older", createdAtMillis = 100L, updatedAtMillis = 100L, lines = listOf(line1, line2))
        val newer = ChainSheet(id = "s2", title = "Newer", createdAtMillis = 200L, updatedAtMillis = 500L, lines = emptyList())

        chainsRepository.saveSheet(older)
        chainsRepository.saveSheet(newer)

        val sheets = chainsRepository.sheetsFlow.first()
        assertEquals(listOf("s2", "s1"), sheets.map { it.id })
        assertEquals(2, sheets[1].lines.size)
        assertEquals(ChainRoundingMode.DECIMALS_2, sheets[1].lines[0].roundingMode)
        assertEquals(line2.tokens, sheets[1].lines[1].tokens)

        chainsRepository.renameSheet("s1", "Renamed Budget", updatedAtMillis = 900L)
        val afterRename = chainsRepository.sheetsFlow.first()
        assertEquals("s1", afterRename.first().id)
        assertEquals("Renamed Budget", afterRename.first().title)
    }

    @Test
    fun deleteSheet_cascadesToDeleteChildLines() = runTest {
        val sheet = ChainSheet(
            id = "cascade_sheet",
            title = "Trip",
            lines = listOf(
                ChainLine(id = "cl1", tokens = listOf(ExprToken.NumberLiteral(rawDigits = "42")))
            )
        )
        chainsRepository.saveSheet(sheet)
        assertEquals(1, chainsRepository.sheetCount())

        chainsRepository.deleteSheet("cascade_sheet")
        assertEquals(0, chainsRepository.sheetCount())
        val remainingLines = database.openHelper.readableDatabase
            .query("SELECT COUNT(*) FROM chains_lines WHERE sheetId = 'cascade_sheet'")
            .use { cursor ->
                cursor.moveToFirst()
                cursor.getInt(0)
            }
        assertEquals(0, remainingLines)
    }

    @Test
    fun migration2To3_preservesExistingHistoryRowsAndCreatesChainsTables() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_v2_v3_test.db"
        context.deleteDatabase(dbName)

        // Create a v2 database manually with one existing history row
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `calculation_history` (" +
                            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "`expression` TEXT NOT NULL, " +
                            "`result` TEXT NOT NULL, " +
                            "`timestampMillis` INTEGER NOT NULL)"
                    )
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_calculation_history_timestampMillis` " +
                            "ON `calculation_history` (`timestampMillis`)"
                    )
                    db.execSQL(
                        "INSERT INTO `calculation_history` (`expression`, `result`, `timestampMillis`) " +
                            "VALUES ('12+30', '42', 123456)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val rawHelper = FrameworkSQLiteOpenHelperFactory().create(config)
        rawHelper.writableDatabase.close()

        // Open with Room v4 + MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4
        val migratedDb = Room.databaseBuilder(context, CalculatorDatabase::class.java, dbName)
            .addMigrations(
                CalculatorDatabase.MIGRATION_1_2,
                CalculatorDatabase.MIGRATION_2_3,
                CalculatorDatabase.MIGRATION_3_4
            )
            .allowMainThreadQueries()
            .build()
        try {
            val history = migratedDb.historyDao().getAllHistory().first()
            assertEquals(1, history.size)
            assertEquals("12+30", history.first().expression)
            assertEquals("42", history.first().result)

            val repo = ChainsRepository(migratedDb.chainsDao())
            repo.saveSheet(ChainSheet(id = "after_mig", title = "After Migration", lines = emptyList()))
            assertTrue(repo.sheetsFlow.first().any { it.id == "after_mig" })
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
