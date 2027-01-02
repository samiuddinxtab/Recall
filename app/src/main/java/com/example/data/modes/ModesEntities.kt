package com.example.data.modes

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tax_presets",
    indices = [Index(value = ["sortOrder"])]
)
data class TaxPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val primaryRatePercent: String,
    val splitSecondaryEnabled: Boolean,
    val isDefault: Boolean,
    val sortOrder: Int
)

@Entity(
    tableName = "financial_scenarios",
    indices = [Index(value = ["createdAtMillis"]), Index(value = ["toolType"])]
)
data class FinancialScenarioEntity(
    @PrimaryKey val id: String,
    val toolType: String,
    val title: String,
    val summaryLine: String,
    val payloadEncoded: String,
    val createdAtMillis: Long
)

@Entity(
    tableName = "currency_profiles",
    indices = [Index(value = ["updatedAtMillis"])]
)
data class CurrencyProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val note: String,
    val isActive: Boolean,
    val isBaseline: Boolean,
    val updatedAtMillis: Long
)

@Entity(
    tableName = "currency_rates",
    primaryKeys = ["profileId", "code"],
    foreignKeys = [
        ForeignKey(
            entity = CurrencyProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["profileId"])]
)
data class CurrencyRateEntity(
    val profileId: String,
    val code: String,
    val rateFromUsd: String,
    val isCustomOverride: Boolean,
    val baselineDate: String,
    val updatedAtMillis: Long
)
