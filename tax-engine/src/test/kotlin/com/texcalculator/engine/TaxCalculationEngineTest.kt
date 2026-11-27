package com.texcalculator.engine

import com.texcalculator.engine.model.*
import com.texcalculator.engine.rules.BundledRuleCatalog
import com.texcalculator.engine.validation.RulePackValidator
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal

class TaxCalculationEngineTest {
    private val engine = TaxCalculationEngine()
    private val bd = BundledRuleCatalog.jurisdictions.first { it.countryCode == "BD" }
    private val bdIncome2026 = BundledRuleCatalog.rulePacks.first { it.id == "bd-income-tax-2026-27" }
    private val bdIncome2024 = BundledRuleCatalog.rulePacks.first { it.id == "bd-income-tax-2024-25" }
    private val bdCorporate2026 = BundledRuleCatalog.rulePacks.first { it.id == "bd-corporate-tax-2026-27" }
    private val bdVat2026 = BundledRuleCatalog.rulePacks.first { it.id == "bd-vat-2026-27" }
    private val bdWithholding2026 = BundledRuleCatalog.rulePacks.first { it.id == "bd-withholding-2026-27" }

    @Test
    fun `bd ay 2026-27 income below threshold returns zero tax`() {
        val outcome = engine.calculatePersonalIncomeTax(
            jurisdiction = bd,
            rulePack = bdIncome2026,
            request = PersonalIncomeTaxRequest(
                jurisdictionCode = "BD",
                taxYear = "2025-2026",
                taxpayerCategory = TaxpayerCategory.GENERAL,
                salaryIncome = BigDecimal("450000"), // 1/3rd = 150,000 exempt -> taxable 300,000 < 400,000
                applyStandardSalaryExemption = true
            )
        )
        assertTrue(outcome is CalculationOutcome.Success)
        val res = (outcome as CalculationOutcome.Success).result
        assertEquals(BigDecimal("150000.00"), res.exemptionsAmount)
        assertEquals(BigDecimal("300000.00"), res.taxableBase)
        assertEquals(BigDecimal("0.00"), res.finalPayableAmount)
        assertFalse(res.minimumTaxApplied)
    }

    @Test
    fun `bd ay 2026-27 progressive brackets and section 78 rebate calculate accurately`() {
        // Gross salary 12,00,000 -> 1/3rd = 4,00,000 exempt -> taxable = 8,00,000
        // Slabs: 4,00,000 @ 0% = 0; 3,00,000 @ 10% = 30,000; 1,00,000 @ 15% = 15,000 => Gross tax = 45,000
        // Investment 2,40,000: min(3% of 8,00,000 = 24,000; 10% of 2,40,000 = 24,000; cap 7,50,000) = 24,000
        // Net payable = 45,000 - 24,000 = 21,000
        val outcome = engine.calculatePersonalIncomeTax(
            jurisdiction = bd,
            rulePack = bdIncome2026,
            request = PersonalIncomeTaxRequest(
                jurisdictionCode = "BD",
                taxYear = "2025-2026",
                taxpayerCategory = TaxpayerCategory.GENERAL,
                salaryIncome = BigDecimal("1200000"),
                eligibleInvestments = BigDecimal("240000"),
                applyStandardSalaryExemption = true
            )
        )
        assertTrue(outcome is CalculationOutcome.Success)
        val res = (outcome as CalculationOutcome.Success).result
        assertEquals(BigDecimal("400000.00"), res.exemptionsAmount)
        assertEquals(BigDecimal("800000.00"), res.taxableBase)
        assertEquals(BigDecimal("45000.00"), res.grossTaxAmount)
        assertEquals(BigDecimal("24000.00"), res.taxCreditsAndRebates)
        assertEquals(BigDecimal("21000.00"), res.finalPayableAmount)
        assertEquals(BigDecimal("15.00"), res.marginalTaxRatePercent)
        assertEquals(BigDecimal("1.75"), res.effectiveTaxRatePercent) // 21,000 / 12,00,000 = 1.75%
        assertEquals(BigDecimal("1750.00"), res.monthlyEstimate)
    }

    @Test
    fun `bd ay 2026-27 minimum tax floor applies when rebate drops tax below 5000`() {
        // Taxable 4,20,000 -> 20,000 @ 10% = 2,000 < 5,000 -> Minimum tax 5,000 applies
        val outcome = engine.calculatePersonalIncomeTax(
            jurisdiction = bd,
            rulePack = bdIncome2026,
            request = PersonalIncomeTaxRequest(
                jurisdictionCode = "BD",
                taxYear = "2025-2026",
                taxpayerCategory = TaxpayerCategory.GENERAL,
                businessIncome = BigDecimal("420000"),
                applyStandardSalaryExemption = false
            )
        )
        assertTrue(outcome is CalculationOutcome.Success)
        val res = (outcome as CalculationOutcome.Success).result
        assertTrue(res.minimumTaxApplied)
        assertEquals(BigDecimal("5000.00"), res.finalPayableAmount)
    }

    @Test
    fun `bd ay 2024-25 archived rule uses 350000 threshold and 5 percent first slab`() {
        // Taxable 5,00,000 -> 3,50,000 @ 0% + 1,00,000 @ 5% (5,000) + 50,000 @ 10% (5,000) = 10,000
        val outcome = engine.calculatePersonalIncomeTax(
            jurisdiction = bd,
            rulePack = bdIncome2024,
            request = PersonalIncomeTaxRequest(
                jurisdictionCode = "BD",
                taxYear = "2023-2024",
                taxpayerCategory = TaxpayerCategory.GENERAL,
                businessIncome = BigDecimal("500000"),
                applyStandardSalaryExemption = false
            )
        )
        assertTrue(outcome is CalculationOutcome.Success)
        val res = (outcome as CalculationOutcome.Success).result
        assertEquals("v2024.1", res.ruleVersion)
        assertEquals(BigDecimal("10000.00"), res.finalPayableAmount)
        assertEquals(BigDecimal("10.00"), res.marginalTaxRatePercent)
    }

    @Test
    fun `bd wealth surcharge applies above 4 crore net wealth`() {
        val outcome = engine.calculatePersonalIncomeTax(
            jurisdiction = bd,
            rulePack = bdIncome2026,
            request = PersonalIncomeTaxRequest(
                jurisdictionCode = "BD",
                taxYear = "2025-2026",
                taxpayerCategory = TaxpayerCategory.GENERAL,
                businessIncome = BigDecimal("1100000"), // 0(4L) + 30k(3L@10%) + 60k(4L@15%) = 90,000
                declaredNetWealth = BigDecimal("50000000"), // 5 Cr -> 10% surcharge = 9,000
                applyStandardSalaryExemption = false
            )
        )
        assertTrue(outcome is CalculationOutcome.Success)
        val res = (outcome as CalculationOutcome.Success).result
        assertEquals(BigDecimal("90000.00"), res.grossTaxAmount)
        assertEquals(BigDecimal("9000.00"), res.surchargeAmount)
        assertEquals(BigDecimal("99000.00"), res.finalPayableAmount)
    }

    @Test
    fun `bd corporate tax applies bank compliance discount and minimum turnover tax`() {
        val outcome = engine.calculateBusinessTax(
            jurisdiction = bd,
            rulePack = bdCorporate2026,
            request = BusinessTaxRequest(
                jurisdictionCode = "BD",
                taxYear = "2025-2026",
                entityType = CorporateEntityType.NON_PUBLIC_PRIVATE, // 25% bank compliant vs 27.5%
                allTransactionsViaBank = true,
                annualGrossTurnover = BigDecimal("100000000"), // 10 Cr -> 0.6% = 6,00,000 min tax
                allowableBusinessExpenses = BigDecimal("99000000") // Net profit 10,00,000 -> 25% = 2,50,000 < 6,00,000
            )
        )
        assertTrue(outcome is CalculationOutcome.Success)
        val res = (outcome as CalculationOutcome.Success).result
        assertTrue(res.minimumTaxApplied)
        assertEquals(BigDecimal("600000.00"), res.finalPayableAmount)
    }

    @Test
    fun `vat exclusive and inclusive round-trip precision with BigDecimal`() {
        val addVat = engine.calculateVat(
            jurisdiction = bd,
            rulePack = bdVat2026,
            request = VatCalculationRequest(
                jurisdictionCode = "BD",
                taxYear = "2025-2026",
                mode = CalculationMode.EXCLUSIVE_TO_INCLUSIVE,
                amount = BigDecimal("10000.00"),
                vatRatePercent = BigDecimal("15.00")
            )
        )
        assertTrue(addVat is CalculationOutcome.Success)
        val addRes = (addVat as CalculationOutcome.Success).result
        assertEquals(BigDecimal("1500.00"), addRes.finalPayableAmount)
        assertEquals(BigDecimal("11500.00"), addRes.grossAmount)

        val removeVat = engine.calculateVat(
            jurisdiction = bd,
            rulePack = bdVat2026,
            request = VatCalculationRequest(
                jurisdictionCode = "BD",
                taxYear = "2025-2026",
                mode = CalculationMode.INCLUSIVE_TO_EXCLUSIVE,
                amount = BigDecimal("11500.00"),
                vatRatePercent = BigDecimal("15.00")
            )
        )
        assertTrue(removeVat is CalculationOutcome.Success)
        val remRes = (removeVat as CalculationOutcome.Success).result
        assertEquals(BigDecimal("10000.00"), remRes.taxableBase)
        assertEquals(BigDecimal("1500.00"), remRes.finalPayableAmount)
    }

    @Test
    fun `withholding tds and vds applies 50 percent penalty when TIN is missing`() {
        val outcome = engine.calculateWithholding(
            jurisdiction = bd,
            rulePack = bdWithholding2026,
            request = WithholdingTaxRequest(
                jurisdictionCode = "BD",
                taxYear = "2025-2026",
                category = WithholdingCategory.CONTRACTOR_SUPPLY,
                grossInvoiceAmount = BigDecimal("100000"),
                tdsRatePercent = BigDecimal("5.00"),
                vdsRatePercent = BigDecimal("7.50"),
                applyTds = true,
                applyVds = true,
                hasValidTinAndPsr = false // 5% * 1.5 = 7.5% TDS + 7.5% VDS = 15,000
            )
        )
        assertTrue(outcome is CalculationOutcome.Success)
        val res = (outcome as CalculationOutcome.Success).result
        assertEquals(BigDecimal("15000.00"), res.finalPayableAmount)
        assertEquals(BigDecimal("85000.00"), res.netProceedsOrTotalAmount)
    }

    @Test
    fun `unsupported jurisdiction fails explicitly and never returns zero`() {
        val us = BundledRuleCatalog.jurisdictions.first { it.countryCode == "US" }
        val outcome = engine.calculatePersonalIncomeTax(
            jurisdiction = us,
            rulePack = bdIncome2026,
            request = PersonalIncomeTaxRequest(
                jurisdictionCode = "US",
                taxYear = "2025-2026",
                taxpayerCategory = TaxpayerCategory.GENERAL,
                salaryIncome = BigDecimal("100000")
            )
        )
        assertTrue(outcome is CalculationOutcome.Failure)
        val err = (outcome as CalculationOutcome.Failure).error
        assertTrue(err is TaxEngineException.UnsupportedJurisdiction)
        assertTrue(err.message!!.contains("not yet verified"))
    }

    @Test
    fun `negative input and checksum tampering are rejected`() {
        val negative = engine.calculatePersonalIncomeTax(
            jurisdiction = bd,
            rulePack = bdIncome2026,
            request = PersonalIncomeTaxRequest(
                jurisdictionCode = "BD",
                taxYear = "2025-2026",
                taxpayerCategory = TaxpayerCategory.GENERAL,
                salaryIncome = BigDecimal("-100")
            )
        )
        assertTrue(negative is CalculationOutcome.Failure)

        val tampered = bdIncome2026.copy(sha256Checksum = "00000000deadbeef")
        assertTrue(RulePackValidator.validateForExecution(tampered).isFailure)
    }
}
