package com.texcalculator.engine.model

import java.math.BigDecimal

sealed class TaxEngineException(message: String) : IllegalArgumentException(message) {
    class InvalidInput(val field: String, val reason: String) : TaxEngineException("$field: $reason")
    class UnsupportedJurisdiction(val countryCode: String) :
        TaxEngineException("Tax rules are not yet verified for this country ($countryCode).")
    class UnverifiedRulePack(val ruleId: String, val status: VerificationStatus) :
        TaxEngineException("Rule pack $ruleId is $status and cannot be used for production calculation.")
    class InvalidRuleConfiguration(val ruleId: String, val reason: String) :
        TaxEngineException("Invalid rule pack $ruleId: $reason")
}

sealed class CalculationOutcome<out T> {
    data class Success<T>(val result: T) : CalculationOutcome<T>()
    data class Failure(val error: TaxEngineException) : CalculationOutcome<Nothing>()
}

data class AppliedBracket(
    val index: Int,
    val labelEn: String,
    val labelBn: String,
    val lowerBound: BigDecimal,
    val upperBound: BigDecimal?,
    val ratePercent: BigDecimal,
    val taxableInBracket: BigDecimal,
    val taxAmount: BigDecimal
)

data class InputSummaryItem(
    val key: String,
    val labelEn: String,
    val labelBn: String,
    val displayValue: String
)

data class TaxCalculationOutput(
    val calculationType: TaxType,
    val jurisdictionCode: String,
    val jurisdictionNameEn: String,
    val jurisdictionNameBn: String,
    val currencyCode: String,
    val currencySymbol: String,
    val taxYear: String,
    val assessmentYear: String,
    val rulePackId: String,
    val ruleVersion: String,
    val sourceTitle: String,
    val sourceUrl: String,
    val lastVerifiedAt: String,
    val verificationStatus: VerificationStatus,
    val inputSummary: List<InputSummaryItem>,
    val grossAmount: BigDecimal,
    val exemptionsAmount: BigDecimal,
    val deductionsAmount: BigDecimal,
    val taxableBase: BigDecimal,
    val appliedBrackets: List<AppliedBracket>,
    val grossTaxAmount: BigDecimal,
    val taxCreditsAndRebates: BigDecimal,
    val surchargeAmount: BigDecimal,
    val minimumTaxApplied: Boolean,
    val minimumTaxAmount: BigDecimal,
    val taxAlreadyPaid: BigDecimal,
    val supplementaryDutyAmount: BigDecimal = BigDecimal.ZERO,
    val finalPayableAmount: BigDecimal,
    val refundableAmount: BigDecimal = BigDecimal.ZERO,
    val netProceedsOrTotalAmount: BigDecimal,
    val monthlyEstimate: BigDecimal,
    val effectiveTaxRatePercent: BigDecimal,
    val marginalTaxRatePercent: BigDecimal?,
    val disclaimerEn: String,
    val disclaimerBn: String
)
