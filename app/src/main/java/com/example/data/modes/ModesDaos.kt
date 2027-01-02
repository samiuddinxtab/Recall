package com.example.data.modes

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface FinancialDao {
    @Query("SELECT * FROM tax_presets ORDER BY sortOrder ASC, name ASC")
    fun observeTaxPresets(): Flow<List<TaxPresetEntity>>

    @Query("SELECT COUNT(*) FROM tax_presets")
    suspend fun countTaxPresets(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTaxPreset(preset: TaxPresetEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTaxPresetsIgnore(presets: List<TaxPresetEntity>)

    @Query("DELETE FROM tax_presets WHERE id = :id")
    suspend fun deleteTaxPresetById(id: String)

    @Query("SELECT * FROM financial_scenarios ORDER BY createdAtMillis DESC")
    fun observeScenarios(): Flow<List<FinancialScenarioEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScenario(scenario: FinancialScenarioEntity)

    @Query("DELETE FROM financial_scenarios WHERE id = :id")
    suspend fun deleteScenarioById(id: String)

    @Query("DELETE FROM financial_scenarios")
    suspend fun clearAllScenarios()
}

@Dao
interface CurrencyDao {
    @Query("SELECT * FROM currency_profiles ORDER BY isBaseline DESC, updatedAtMillis DESC")
    fun observeProfiles(): Flow<List<CurrencyProfileEntity>>

    @Query("SELECT COUNT(*) FROM currency_profiles")
    suspend fun countProfiles(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: CurrencyProfileEntity)

    @Query("UPDATE currency_profiles SET isActive = CASE WHEN id = :profileId THEN 1 ELSE 0 END")
    suspend fun markActiveProfile(profileId: String)

    @Query("DELETE FROM currency_profiles WHERE id = :profileId AND isBaseline = 0")
    suspend fun deleteCustomProfile(profileId: String)

    @Query("SELECT * FROM currency_rates WHERE profileId = :profileId ORDER BY code ASC")
    fun observeRatesForProfile(profileId: String): Flow<List<CurrencyRateEntity>>

    @Query("SELECT * FROM currency_rates WHERE profileId = :profileId ORDER BY code ASC")
    suspend fun getRatesForProfile(profileId: String): List<CurrencyRateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRates(rates: List<CurrencyRateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRate(rate: CurrencyRateEntity)

    @Transaction
    suspend fun setActiveAndTouch(profileId: String, nowMillis: Long) {
        markActiveProfile(profileId)
        touchProfile(profileId, nowMillis)
    }

    @Query("UPDATE currency_profiles SET updatedAtMillis = :nowMillis WHERE id = :profileId")
    suspend fun touchProfile(profileId: String, nowMillis: Long)
}
