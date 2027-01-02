package com.example.data.modes

import com.example.domain.modes.CurrencyEngine
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.util.UUID

/**
 * Local offline repository for custom Tax/GST presets and saved Financial scenarios.
 */
class FinancialRepository(private val dao: FinancialDao) {

    fun observeTaxPresets(): Flow<List<TaxPresetEntity>> = dao.observeTaxPresets()
    fun observeScenarios(): Flow<List<FinancialScenarioEntity>> = dao.observeScenarios()

    suspend fun ensureDefaultTaxPresets() {
        if (dao.countTaxPresets() > 0) return
        val defaults = listOf(
            TaxPresetEntity("tax_gst_5", "GST 5%", "5", true, true, 0),
            TaxPresetEntity("tax_gst_12", "GST 12%", "12", true, true, 1),
            TaxPresetEntity("tax_gst_18", "GST 18%", "18", true, true, 2),
            TaxPresetEntity("tax_gst_28", "GST 28%", "28", true, true, 3),
            TaxPresetEntity("tax_vat_20", "VAT 20%", "20", false, true, 4),
            TaxPresetEntity("tax_sales_8", "Sales 8.25%", "8.25", false, true, 5)
        )
        dao.insertTaxPresetsIgnore(defaults)
    }

    suspend fun saveTaxPreset(
        name: String,
        ratePercent: String,
        splitEqual: Boolean,
        existingId: String? = null
    ): TaxPresetEntity {
        val entity = TaxPresetEntity(
            id = existingId ?: "tax_${UUID.randomUUID()}",
            name = name.trim().ifBlank { "Custom $ratePercent%" },
            primaryRatePercent = ratePercent.trim(),
            splitSecondaryEnabled = splitEqual,
            isDefault = false,
            sortOrder = 50
        )
        dao.upsertTaxPreset(entity)
        return entity
    }

    suspend fun restoreTaxPreset(preset: TaxPresetEntity) {
        dao.upsertTaxPreset(preset)
    }

    suspend fun deleteTaxPreset(id: String) {
        dao.deleteTaxPresetById(id)
    }

    suspend fun saveScenario(
        toolType: String,
        title: String,
        summaryLine: String,
        payloadEncoded: String
    ): FinancialScenarioEntity {
        val entity = FinancialScenarioEntity(
            id = "scn_${UUID.randomUUID()}",
            toolType = toolType,
            title = title.trim().ifBlank { "$toolType Snapshot" },
            summaryLine = summaryLine.trim(),
            payloadEncoded = payloadEncoded,
            createdAtMillis = System.currentTimeMillis()
        )
        dao.upsertScenario(entity)
        return entity
    }

    suspend fun restoreScenario(scenario: FinancialScenarioEntity) {
        dao.upsertScenario(scenario)
    }

    suspend fun deleteScenario(id: String) {
        dao.deleteScenarioById(id)
    }

    suspend fun clearAllScenarios() {
        dao.clearAllScenarios()
    }
}

/**
 * Strictly offline repository managing bundled 24-currency baseline rates,
 * custom per-currency overrides, Quick-Paste imports, and named Travel Rate Profiles.
 */
class CurrencyRepository(private val dao: CurrencyDao) {

    fun observeProfiles(): Flow<List<CurrencyProfileEntity>> = dao.observeProfiles()
    fun observeRates(profileId: String): Flow<List<CurrencyRateEntity>> = dao.observeRatesForProfile(profileId)

    suspend fun ensureBaselineProfileSeeded() {
        if (dao.countProfiles() > 0) return
        val now = System.currentTimeMillis()
        val baselineProfile = CurrencyProfileEntity(
            id = BASELINE_PROFILE_ID,
            name = "Offline Baseline",
            note = "Pre-bundled reference rates (${CurrencyEngine.BASELINE_DATE})",
            isActive = true,
            isBaseline = true,
            updatedAtMillis = now
        )
        dao.upsertProfile(baselineProfile)
        dao.upsertRates(buildBaselineRates(BASELINE_PROFILE_ID, now))
    }

    suspend fun createTravelProfile(name: String, note: String, cloneFromProfileId: String): CurrencyProfileEntity {
        val now = System.currentTimeMillis()
        val id = "trip_${UUID.randomUUID()}"
        val profile = CurrencyProfileEntity(
            id = id,
            name = name.trim().ifBlank { "Travel Profile" },
            note = note.trim(),
            isActive = true,
            isBaseline = false,
            updatedAtMillis = now
        )
        dao.upsertProfile(profile)
        val sourceRates = dao.getRatesForProfile(cloneFromProfileId)
        val cloned = if (sourceRates.isNotEmpty()) {
            sourceRates.map { it.copy(profileId = id, updatedAtMillis = now) }
        } else {
            buildBaselineRates(id, now)
        }
        dao.upsertRates(cloned)
        dao.setActiveAndTouch(id, now)
        return profile
    }

    suspend fun setActiveProfile(profileId: String) {
        dao.setActiveAndTouch(profileId, System.currentTimeMillis())
    }

    suspend fun deleteProfile(profileId: String) {
        dao.deleteCustomProfile(profileId)
        dao.setActiveAndTouch(BASELINE_PROFILE_ID, System.currentTimeMillis())
    }

    suspend fun setCustomRate(profileId: String, code: String, rateFromUsd: BigDecimal) {
        if (rateFromUsd <= BigDecimal.ZERO || code.equals("USD", ignoreCase = true)) return
        val now = System.currentTimeMillis()
        dao.upsertRate(
            CurrencyRateEntity(
                profileId = profileId,
                code = code.uppercase(),
                rateFromUsd = rateFromUsd.stripTrailingZeros().toPlainString(),
                isCustomOverride = true,
                baselineDate = CurrencyEngine.BASELINE_DATE,
                updatedAtMillis = now
            )
        )
        dao.touchProfile(profileId, now)
    }

    suspend fun applyQuickPasteRates(profileId: String, parsed: List<CurrencyEngine.ParsedRate>) {
        if (parsed.isEmpty()) return
        val now = System.currentTimeMillis()
        val entities = parsed.map {
            CurrencyRateEntity(
                profileId = profileId,
                code = it.code,
                rateFromUsd = it.rateFromUsd.stripTrailingZeros().toPlainString(),
                isCustomOverride = true,
                baselineDate = CurrencyEngine.BASELINE_DATE,
                updatedAtMillis = now
            )
        }
        dao.upsertRates(entities)
        dao.touchProfile(profileId, now)
    }

    suspend fun resetProfileToBaseline(profileId: String) {
        val now = System.currentTimeMillis()
        dao.upsertRates(buildBaselineRates(profileId, now))
        dao.touchProfile(profileId, now)
    }

    private fun buildBaselineRates(profileId: String, now: Long): List<CurrencyRateEntity> =
        CurrencyEngine.supportedCurrencies.map { info ->
            CurrencyRateEntity(
                profileId = profileId,
                code = info.code,
                rateFromUsd = info.baselineRateFromUsd,
                isCustomOverride = false,
                baselineDate = CurrencyEngine.BASELINE_DATE,
                updatedAtMillis = now
            )
        }

    companion object {
        const val BASELINE_PROFILE_ID = "profile_baseline"
    }
}
