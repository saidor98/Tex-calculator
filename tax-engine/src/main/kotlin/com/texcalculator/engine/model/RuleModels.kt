package com.texcalculator.engine.model

import kotlinx.serialization.Serializable
import java.math.BigDecimal

@Serializable
enum class TaxType {
    PERSONAL_INCOME,
    BUSINESS_CORPORATE,
    VAT,
    GST,
    SALES_TAX,
    WITHHOLDING,
    INCLUSIVE_EXCLUSIVE
}

@Serializable
enum class VerificationStatus {
    VERIFIED,
    PENDING_VERIFICATION,
    UNVERIFIED,
    ARCHIVED
}

@Serializable
enum class TaxpayerCategory {
    GENERAL,
    WOMAN_OR_SENIOR_65,
    DISABLED_OR_THIRD_GENDER,
    GAZETTED_FREEDOM_FIGHTER
}

@Serializable
enum class CorporateEntityType {
    PUBLIC_TRADED_GE_10_IPO,
    PUBLIC_TRADED_LT_10_IPO,
    NON_PUBLIC_PRIVATE,
    BANK_INSURANCE_FI_PUBLIC,
    BANK_INSURANCE_FI_NON_PUBLIC,
    MOBILE_OPERATOR,
    TOBACCO_MANUFACTURER,
    RMG_GENERAL
}

@Serializable
enum class WithholdingCategory {
    CONSULTANCY_INDIVIDUAL,
    CONSULTANCY_ENTITY,
    CONTRACTOR_SUPPLY,
    OFFICE_PROPERTY_RENT,
    ADVERTISING_MEDIA,
    CUSTOM
}

@Serializable
enum class CalculationMode {
    EXCLUSIVE_TO_INCLUSIVE,
    INCLUSIVE_TO_EXCLUSIVE
}

@Serializable
data class TaxJurisdiction(
    val id: String,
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
    val verificationStatus: VerificationStatus,
    val supportedTaxTypes: List<TaxType>
)

@Serializable
data class TaxRulePack(
    val id: String,
    val jurisdictionId: String,
    val countryCode: String,
    val taxType: TaxType,
    val taxYear: String,
    val assessmentYear: String,
    val version: String,
    val effectiveFrom: String,
    val effectiveUntil: String?,
    val verificationStatus: VerificationStatus,
    val sourceUrl: String,
    val sourceTitle: String,
    val lastVerifiedAt: String,
    val sha256Checksum: String,
    val configurationJson: String
)

@Serializable
data class TaxBracket(
    val lowerBound: String,
    val upperBound: String?,
    val ratePercent: String,
    val labelEn: String,
    val labelBn: String
) {
    fun lowerDecimal(): BigDecimal = BigDecimal(lowerBound)
    fun upperDecimal(): BigDecimal? = upperBound?.let { BigDecimal(it) }
    fun rateDecimal(): BigDecimal = BigDecimal(ratePercent)
}

@Serializable
data class BangladeshIncomeTaxConfig(
    val currencyScale: Int = 2,
    val thresholds: Map<TaxpayerCategory, String>,
    val disabledDependentExtraThreshold: String = "50000",
    val progressiveBandsAboveThreshold: List<SlabBandConfig>,
    val salaryExemptionNumerator: String = "1",
    val salaryExemptionDenominator: String = "3",
    val salaryExemptionCap: String = "500000",
    val investmentRebateTotalIncomeRatePercent: String = "3",
    val investmentRebateEligibleRatePercent: String = "10",
    val investmentRebateCap: String = "750000",
    val minimumTaxStandard: String = "5000",
    val minimumTaxNewTaxpayer: String = "1000",
    val wealthSurchargeSlabs: List<SurchargeSlabConfig>
)

@Serializable
data class SlabBandConfig(
    val bandWidth: String?, // null = remaining balance
    val ratePercent: String,
    val labelEn: String,
    val labelBn: String
)

@Serializable
data class SurchargeSlabConfig(
    val minNetWealthInclusive: String,
    val maxNetWealthExclusive: String?,
    val surchargeRatePercent: String
)

@Serializable
data class CorporateRateEntry(
    val entityType: CorporateEntityType,
    val labelEn: String,
    val labelBn: String,
    val standardRatePercent: String,
    val bankCompliantRatePercent: String,
    val supportsBankComplianceDiscount: Boolean = true
)

@Serializable
data class BangladeshCorporateTaxConfig(
    val currencyScale: Int = 2,
    val minimumTurnoverTaxRatePercent: String = "0.60",
    val rates: List<CorporateRateEntry>
)

@Serializable
data class VatRatePreset(
    val id: String,
    val labelEn: String,
    val labelBn: String,
    val ratePercent: String
)

@Serializable
data class BangladeshVatConfig(
    val currencyScale: Int = 2,
    val presets: List<VatRatePreset>
)

@Serializable
data class WithholdingRatePreset(
    val category: WithholdingCategory,
    val labelEn: String,
    val labelBn: String,
    val tdsRatePercent: String,
    val vdsRatePercent: String,
    val noTinMultiplierPercent: String = "150", // 50% extra when TIN/PSR missing
    val sectionReference: String
)

@Serializable
data class BangladeshWithholdingConfig(
    val currencyScale: Int = 2,
    val presets: List<WithholdingRatePreset>
)
