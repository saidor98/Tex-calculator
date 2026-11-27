package com.texcalculator.engine.model

import java.math.BigDecimal

data class PersonalIncomeTaxRequest(
    val jurisdictionCode: String,
    val taxYear: String,
    val taxpayerCategory: TaxpayerCategory,
    val hasDisabledDependent: Boolean = false,
    val isNewTaxpayer: Boolean = false,
    val isMonthlyInput: Boolean = false,
    val salaryIncome: BigDecimal = BigDecimal.ZERO,
    val businessIncome: BigDecimal = BigDecimal.ZERO,
    val rentalIncome: BigDecimal = BigDecimal.ZERO,
    val otherIncome: BigDecimal = BigDecimal.ZERO,
    val applyStandardSalaryExemption: Boolean = true,
    val customExemptions: BigDecimal = BigDecimal.ZERO,
    val eligibleInvestments: BigDecimal = BigDecimal.ZERO,
    val tdsAndAdvanceTaxPaid: BigDecimal = BigDecimal.ZERO,
    val declaredNetWealth: BigDecimal = BigDecimal.ZERO,
    val hasMultipleVehiclesOrLargeProperty: Boolean = false
)

data class BusinessTaxRequest(
    val jurisdictionCode: String,
    val taxYear: String,
    val entityType: CorporateEntityType,
    val allTransactionsViaBank: Boolean = true,
    val annualGrossTurnover: BigDecimal,
    val allowableBusinessExpenses: BigDecimal = BigDecimal.ZERO,
    val netProfitOverride: BigDecimal? = null,
    val advanceCorporateTaxPaid: BigDecimal = BigDecimal.ZERO
)

data class VatCalculationRequest(
    val jurisdictionCode: String,
    val taxYear: String,
    val mode: CalculationMode,
    val amount: BigDecimal,
    val vatRatePercent: BigDecimal,
    val supplementaryDutyPercent: BigDecimal = BigDecimal.ZERO,
    val isCustomRate: Boolean = false
)

data class IndirectTaxRequest(
    val taxType: TaxType, // GST, SALES_TAX, or INCLUSIVE_EXCLUSIVE
    val jurisdictionCode: String,
    val currencyCode: String,
    val currencySymbol: String,
    val mode: CalculationMode,
    val amount: BigDecimal,
    val primaryRatePercent: BigDecimal,
    val localSurtaxPercent: BigDecimal = BigDecimal.ZERO,
    val taxYear: String = "Custom"
)

data class WithholdingTaxRequest(
    val jurisdictionCode: String,
    val taxYear: String,
    val category: WithholdingCategory,
    val grossInvoiceAmount: BigDecimal,
    val tdsRatePercent: BigDecimal,
    val vdsRatePercent: BigDecimal = BigDecimal.ZERO,
    val applyTds: Boolean = true,
    val applyVds: Boolean = false,
    val hasValidTinAndPsr: Boolean = true
)
