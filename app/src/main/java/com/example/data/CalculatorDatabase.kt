package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

import com.example.data.modes.CurrencyDao
import com.example.data.modes.CurrencyProfileEntity
import com.example.data.modes.CurrencyRateEntity
import com.example.data.modes.FinancialDao
import com.example.data.modes.FinancialScenarioEntity
import com.example.data.modes.TaxPresetEntity

/**
 * Local Room database storing completed calculator history entries, Chains sheets,
 * Financial tax presets/scenarios, and offline Currency travel rate profiles.
 */
@Database(
    entities = [
        HistoryEntity::class,
        ChainSheetEntity::class,
        ChainLineEntity::class,
        TaxPresetEntity::class,
        FinancialScenarioEntity::class,
        CurrencyProfileEntity::class,
        CurrencyRateEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class CalculatorDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
    abstract fun chainsDao(): ChainsDao
    abstract fun financialDao(): FinancialDao
    abstract fun currencyDao(): CurrencyDao

    companion object {
        const val DATABASE_NAME = "calculator_history.db"

        /**
         * Adds index on `timestampMillis` for fast sorting and auto-delete pruning
         * while preserving all existing history rows.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_calculation_history_timestampMillis` " +
                        "ON `calculation_history` (`timestampMillis`)"
                )
            }
        }

        /**
         * Creates normalized `chains_sheets` and `chains_lines` tables with cascading foreign keys
         * and query indices while preserving all existing `calculation_history` rows.
         */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `chains_sheets` (" +
                        "`id` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`createdAtMillis` INTEGER NOT NULL, " +
                        "`updatedAtMillis` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_chains_sheets_updatedAtMillis` " +
                        "ON `chains_sheets` (`updatedAtMillis`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `chains_lines` (" +
                        "`id` TEXT NOT NULL, " +
                        "`sheetId` TEXT NOT NULL, " +
                        "`position` INTEGER NOT NULL, " +
                        "`label` TEXT NOT NULL, " +
                        "`tokensPayload` TEXT NOT NULL, " +
                        "`formatVersion` INTEGER NOT NULL, " +
                        "`roundingMode` TEXT NOT NULL, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`sheetId`) REFERENCES `chains_sheets`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_chains_lines_sheetId_position` " +
                        "ON `chains_lines` (`sheetId`, `position`)"
                )
            }
        }

        /**
         * Creates local offline tables for Financial presets/scenarios and Currency travel profiles
         * while preserving all existing `calculation_history`, `chains_sheets`, and `chains_lines` rows.
         */
        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tax_presets` (" +
                        "`id` TEXT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`primaryRatePercent` TEXT NOT NULL, " +
                        "`splitSecondaryEnabled` INTEGER NOT NULL, " +
                        "`isDefault` INTEGER NOT NULL, " +
                        "`sortOrder` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_tax_presets_sortOrder` " +
                        "ON `tax_presets` (`sortOrder`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `financial_scenarios` (" +
                        "`id` TEXT NOT NULL, " +
                        "`toolType` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`summaryLine` TEXT NOT NULL, " +
                        "`payloadEncoded` TEXT NOT NULL, " +
                        "`createdAtMillis` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_financial_scenarios_createdAtMillis` " +
                        "ON `financial_scenarios` (`createdAtMillis`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_financial_scenarios_toolType` " +
                        "ON `financial_scenarios` (`toolType`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `currency_profiles` (" +
                        "`id` TEXT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`note` TEXT NOT NULL, " +
                        "`isActive` INTEGER NOT NULL, " +
                        "`isBaseline` INTEGER NOT NULL, " +
                        "`updatedAtMillis` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_currency_profiles_updatedAtMillis` " +
                        "ON `currency_profiles` (`updatedAtMillis`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `currency_rates` (" +
                        "`profileId` TEXT NOT NULL, " +
                        "`code` TEXT NOT NULL, " +
                        "`rateFromUsd` TEXT NOT NULL, " +
                        "`isCustomOverride` INTEGER NOT NULL, " +
                        "`baselineDate` TEXT NOT NULL, " +
                        "`updatedAtMillis` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`profileId`, `code`), " +
                        "FOREIGN KEY(`profileId`) REFERENCES `currency_profiles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_currency_rates_profileId` " +
                        "ON `currency_rates` (`profileId`)"
                )
            }
        }

        @Volatile
        private var INSTANCE: CalculatorDatabase? = null

        fun getInstance(context: Context): CalculatorDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CalculatorDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
