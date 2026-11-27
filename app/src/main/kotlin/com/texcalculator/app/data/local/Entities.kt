package com.texcalculator.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "calculations",
    indices = [
        Index("jurisdictionCode"),
        Index("taxType"),
        Index("isSaved"),
        Index("createdAtEpochMillis")
    ]
)
data class CalculationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val isSaved: Boolean,
    val taxType: String,
    val jurisdictionCode: String,
    val currencyCode: String,
    val currencySymbol: String,
    val taxYear: String,
    val assessmentYear: String,
    val rulePackId: String,
    val ruleVersion: String,
    val sourceTitle: String,
    val sourceUrl: String,
    val grossAmount: String,
    val taxableBase: String,
    val finalPayableAmount: String,
    val effectiveRatePercent: String,
    val marginalRatePercent: String?,
    val monthlyEstimate: String,
    val requestJson: String,
    val outputSnapshotJson: String,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "rule_packs",
    indices = [Index("countryCode"), Index("taxType"), Index("isActive")]
)
data class RulePackEntity(
    @PrimaryKey val idWithVersion: String, // e.g. "bd-income-tax-2026-27@v2026.1"
    val rulePackId: String,
    val jurisdictionId: String,
    val countryCode: String,
    val taxType: String,
    val taxYear: String,
    val assessmentYear: String,
    val version: String,
    val effectiveFrom: String,
    val effectiveUntil: String?,
    val verificationStatus: String,
    val sourceUrl: String,
    val sourceTitle: String,
    val lastVerifiedAt: String,
    val sha256Checksum: String,
    val configurationJson: String,
    val isActive: Boolean
)

@Entity(tableName = "jurisdictions")
data class JurisdictionEntity(
    @PrimaryKey val id: String,
    val countryCode: String,
    val countryName: String,
    val countryNameBn: String,
    val flagEmoji: String,
    val currencyCode: String,
    val currencySymbol: String,
    val locale: String,
    val authorityName: String,
    val authorityUrl: String,
    val isEnabled: Boolean,
    val verificationStatus: String,
    val supportedTaxTypesCsv: String
)
