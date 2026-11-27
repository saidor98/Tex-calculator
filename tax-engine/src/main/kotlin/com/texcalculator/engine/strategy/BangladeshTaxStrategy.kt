package com.texcalculator.engine.strategy

import com.texcalculator.engine.model.*
import com.texcalculator.engine.validation.RulePackValidator
import kotlinx.serialization.json.Json
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

object DecimalMath {
    val MC: MathContext = MathContext.DECIMAL128
    val HUNDRED = BigDecimal("100")
    val TWELVE = BigDecimal("12")

    fun percentOf(amount: BigDecimal, ratePercent: BigDecimal, scale: Int = 2): BigDecimal {
        return amount.multiply(ratePercent, MC)
            .divide(HUNDRED, MC)
            .setScale(scale, RoundingMode.HALF_UP)
    }

    fun ratioPercent(numerator: BigDecimal, denominator: BigDecimal): BigDecimal {
        if (denominator.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO.setScale(2)
        return numerator.multiply(HUNDRED, MC)
            .divide(denominator, 2, RoundingMode.HALF_UP)
    }
}

class BangladeshTaxStrategy(
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
    fun calculatePersonalIncomeTax(
        jurisdiction: TaxJurisdiction,
        rulePack: TaxRulePack,
        request: PersonalIncomeTaxRequest
    ): CalculationOutcome<TaxCalculationOutput> = runCatching {
        RulePackValidator.validateForExecution(rulePack, requireVerified = true).getOrThrow()
        val config = json.decodeFromString<BangladeshIncomeTaxConfig>(rulePack.configurationJson)
        val scale = config.currencyScale

        val multiplier = if (request.isMonthlyInput) DecimalMath.TWELVE else BigDecimal.ONE
        val salaryAnnual = RulePackValidator.requireNonNegative("Salary income", request.salaryIncome)
            .multiply(multiplier, DecimalMath.MC).setScale(scale, RoundingMode.HALF_UP)
        val businessAnnual = RulePackValidator.requireNonNegative("Business income", request.businessIncome)
            .multiply(multiplier, DecimalMath.MC).setScale(scale, RoundingMode.HALF_UP)
        val rentalAnnual = RulePackValidator.requireNonNegative("Rental income", request.rentalIncome)
            .multiply(multiplier, DecimalMath.MC).setScale(scale, RoundingMode.HALF_UP)
        val otherAnnual = RulePackValidator.requireNonNegative("Other income", request.otherIncome)
            .multiply(multiplier, DecimalMath.MC).setScale(scale, RoundingMode.HALF_UP)
        val customExempt = RulePackValidator.requireNonNegative("Custom exemptions", request.customExemptions)
            .multiply(multiplier, DecimalMath.MC).setScale(scale, RoundingMode.HALF_UP)
        val eligibleInvestments = RulePackValidator.requireNonNegative("Eligible investments", request.eligibleInvestments)
            .setScale(scale, RoundingMode.HALF_UP)
        val tdsPaid = RulePackValidator.requireNonNegative("TDS / Advance tax", request.tdsAndAdvanceTaxPaid)
            .setScale(scale, RoundingMode.HALF_UP)
        val netWealth = RulePackValidator.requireNonNegative("Declared net wealth", request.declaredNetWealth)
            .setScale(scale, RoundingMode.HALF_UP)

        val grossIncome = salaryAnnual.add(businessAnnual).add(rentalAnnual).add(otherAnnual)
            .setScale(scale, RoundingMode.HALF_UP)

        // Statutory salary exemption: min(salary * num / den, cap)
        val salaryExemption = if (request.applyStandardSalaryExemption && salaryAnnual > BigDecimal.ZERO) {
            val fraction = salaryAnnual
                .multiply(BigDecimal(config.salaryExemptionNumerator), DecimalMath.MC)
                .divide(BigDecimal(config.salaryExemptionDenominator), scale, RoundingMode.HALF_UP)
            val cap = BigDecimal(config.salaryExemptionCap).setScale(scale, RoundingMode.HALF_UP)
            fraction.min(cap)
        } else {
            BigDecimal.ZERO.setScale(scale)
        }

        val totalExemptions = salaryExemption.add(customExempt).min(grossIncome)
            .setScale(scale, RoundingMode.HALF_UP)
        val taxableIncome = grossIncome.subtract(totalExemptions).max(BigDecimal.ZERO)
            .setScale(scale, RoundingMode.HALF_UP)

        val baseThresholdStr = config.thresholds[request.taxpayerCategory]
            ?: throw TaxEngineException.InvalidRuleConfiguration(rulePack.id, "Missing threshold for ${request.taxpayerCategory}")
        var taxFreeThreshold = BigDecimal(baseThresholdStr).setScale(scale, RoundingMode.HALF_UP)
        if (request.hasDisabledDependent) {
            taxFreeThreshold = taxFreeThreshold.add(BigDecimal(config.disabledDependentExtraThreshold))
                .setScale(scale, RoundingMode.HALF_UP)
        }

        // Progressive bracket evaluation
        val appliedBrackets = mutableListOf<AppliedBracket>()
        var remaining = taxableIncome
        var cursor = BigDecimal.ZERO.setScale(scale)

        // First bracket: 0% up to tax-free threshold
        val zeroSlice = remaining.min(taxFreeThreshold).setScale(scale, RoundingMode.HALF_UP)
        appliedBrackets.add(
            AppliedBracket(
                index = 0,
                labelEn = "Tax-Free Threshold (0%)",
                labelBn = "করমুক্ত আয় সীমা (০%)",
                lowerBound = BigDecimal.ZERO.setScale(scale),
                upperBound = taxFreeThreshold,
                ratePercent = BigDecimal.ZERO.setScale(2),
                taxableInBracket = zeroSlice,
                taxAmount = BigDecimal.ZERO.setScale(scale)
            )
        )
        remaining = remaining.subtract(zeroSlice).max(BigDecimal.ZERO)
        cursor = taxFreeThreshold

        var grossSlabTax = BigDecimal.ZERO.setScale(scale)
        var marginalRate = BigDecimal.ZERO.setScale(2)

        config.progressiveBandsAboveThreshold.forEachIndexed { idx, band ->
            val rate = BigDecimal(band.ratePercent).setScale(2, RoundingMode.HALF_UP)
            val width = band.bandWidth?.let { BigDecimal(it).setScale(scale, RoundingMode.HALF_UP) }
            val upper = width?.let { cursor.add(it).setScale(scale, RoundingMode.HALF_UP) }
            val slice = if (remaining > BigDecimal.ZERO) {
                if (width != null) remaining.min(width) else remaining
            } else {
                BigDecimal.ZERO.setScale(scale)
            }.setScale(scale, RoundingMode.HALF_UP)

            val sliceTax = DecimalMath.percentOf(slice, rate, scale)
            if (slice > BigDecimal.ZERO) {
                marginalRate = rate
            }
            grossSlabTax = grossSlabTax.add(sliceTax).setScale(scale, RoundingMode.HALF_UP)
            appliedBrackets.add(
                AppliedBracket(
                    index = idx + 1,
                    labelEn = band.labelEn,
                    labelBn = band.labelBn,
                    lowerBound = cursor,
                    upperBound = upper,
                    ratePercent = rate,
                    taxableInBracket = slice,
                    taxAmount = sliceTax
                )
            )
            remaining = remaining.subtract(slice).max(BigDecimal.ZERO)
            if (upper != null) {
                cursor = upper
            }
        }

        // Section 78 investment tax rebate: min(3% of taxableIncome, rebateRate% of eligibleInvestments, cap)
        val investmentRebate = if (taxableIncome > taxFreeThreshold && eligibleInvestments > BigDecimal.ZERO && grossSlabTax > BigDecimal.ZERO) {
            val threePercentOfIncome = DecimalMath.percentOf(
                taxableIncome,
                BigDecimal(config.investmentRebateTotalIncomeRatePercent),
                scale
            )
            val percentOfInvestment = DecimalMath.percentOf(
                eligibleInvestments,
                BigDecimal(config.investmentRebateEligibleRatePercent),
                scale
            )
            val cap = BigDecimal(config.investmentRebateCap).setScale(scale, RoundingMode.HALF_UP)
            threePercentOfIncome.min(percentOfInvestment).min(cap).min(grossSlabTax)
                .setScale(scale, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO.setScale(scale)
        }

        val taxAfterRebate = grossSlabTax.subtract(investmentRebate).max(BigDecimal.ZERO)
            .setScale(scale, RoundingMode.HALF_UP)

        // Minimum tax check applies whenever taxableIncome exceeds the tax-free threshold
        val minTaxFloor = if (request.isNewTaxpayer) {
            BigDecimal(config.minimumTaxNewTaxpayer)
        } else {
            BigDecimal(config.minimumTaxStandard)
        }.setScale(scale, RoundingMode.HALF_UP)

        val minimumTaxApplied = taxableIncome > taxFreeThreshold && taxAfterRebate < minTaxFloor
        val regularTaxWithFloor = if (minimumTaxApplied) minTaxFloor else taxAfterRebate

        // Wealth surcharge (calculated on gross regular income tax liability per NBR clarification)
        val surchargeRate = resolveSurchargeRate(config.wealthSurchargeSlabs, netWealth, request.hasMultipleVehiclesOrLargeProperty)
        val surchargeAmount = if (regularTaxWithFloor > BigDecimal.ZERO && surchargeRate > BigDecimal.ZERO) {
            DecimalMath.percentOf(grossSlabTax.max(regularTaxWithFloor), surchargeRate, scale)
        } else {
            BigDecimal.ZERO.setScale(scale)
        }

        val totalAssessedTax = regularTaxWithFloor.add(surchargeAmount).setScale(scale, RoundingMode.HALF_UP)
        val netDiff = totalAssessedTax.subtract(tdsPaid).setScale(scale, RoundingMode.HALF_UP)
        val finalPayable = netDiff.max(BigDecimal.ZERO).setScale(scale, RoundingMode.HALF_UP)
        val refundable = if (netDiff < BigDecimal.ZERO) netDiff.abs().setScale(scale, RoundingMode.HALF_UP) else BigDecimal.ZERO.setScale(scale)
        val monthlyEstimate = finalPayable.divide(DecimalMath.TWELVE, scale, RoundingMode.HALF_UP)
        val effectiveRate = DecimalMath.ratioPercent(totalAssessedTax, grossIncome)

        TaxCalculationOutput(
            calculationType = TaxType.PERSONAL_INCOME,
            jurisdictionCode = jurisdiction.countryCode,
            jurisdictionNameEn = jurisdiction.countryName,
            jurisdictionNameBn = jurisdiction.countryNameBn,
            currencyCode = jurisdiction.currencyCode,
            currencySymbol = jurisdiction.currencySymbol,
            taxYear = rulePack.taxYear,
            assessmentYear = rulePack.assessmentYear,
            rulePackId = rulePack.id,
            ruleVersion = rulePack.version,
            sourceTitle = rulePack.sourceTitle,
            sourceUrl = rulePack.sourceUrl,
            lastVerifiedAt = rulePack.lastVerifiedAt,
            verificationStatus = rulePack.verificationStatus,
            inputSummary = listOf(
                InputSummaryItem("category", "Taxpayer Category", "করদাতার শ্রেণি", request.taxpayerCategory.name),
                InputSummaryItem("grossIncome", "Annual Gross Income", "বার্ষিক মোট আয়", "${jurisdiction.currencySymbol} $grossIncome"),
                InputSummaryItem("investments", "Eligible Investments", "বিনিয়োগকৃত অর্থ", "${jurisdiction.currencySymbol} $eligibleInvestments"),
                InputSummaryItem("tds", "TDS / Advance Paid", "উৎসে ও অগ্রিম কর", "${jurisdiction.currencySymbol} $tdsPaid"),
                InputSummaryItem("netWealth", "Declared Net Wealth", "নিট সম্পদ", "${jurisdiction.currencySymbol} $netWealth")
            ),
            grossAmount = grossIncome,
            exemptionsAmount = totalExemptions,
            deductionsAmount = BigDecimal.ZERO.setScale(scale),
            taxableBase = taxableIncome,
            appliedBrackets = appliedBrackets,
            grossTaxAmount = grossSlabTax,
            taxCreditsAndRebates = investmentRebate,
            surchargeAmount = surchargeAmount,
            minimumTaxApplied = minimumTaxApplied,
            minimumTaxAmount = if (minimumTaxApplied) minTaxFloor else BigDecimal.ZERO.setScale(scale),
            taxAlreadyPaid = tdsPaid,
            finalPayableAmount = finalPayable,
            refundableAmount = refundable,
            netProceedsOrTotalAmount = grossIncome.subtract(totalAssessedTax).max(BigDecimal.ZERO).setScale(scale, RoundingMode.HALF_UP),
            monthlyEstimate = monthlyEstimate,
            effectiveTaxRatePercent = effectiveRate,
            marginalTaxRatePercent = marginalRate,
            disclaimerEn = "Estimate computed offline using ${rulePack.sourceTitle} (${rulePack.version}). Not formal chartered accounting or legal tax filing advice.",
            disclaimerBn = "${rulePack.sourceTitle} (${rulePack.version}) অনুযায়ী অফলাইন হিসাব। এটি আনুষ্ঠানিক কর পরামর্শ বা রিটার্ন দাখিলের বিকল্প নয়।"
        )
    }.fold(
        onSuccess = { CalculationOutcome.Success(it) },
        onFailure = {
            CalculationOutcome.Failure(
                it as? TaxEngineException ?: TaxEngineException.InvalidRuleConfiguration(rulePack.id, it.message ?: "Calculation error")
            )
        }
    )

    private fun resolveSurchargeRate(
        slabs: List<SurchargeSlabConfig>,
        netWealth: BigDecimal,
        hasMultipleVehiclesOrLargeProperty: Boolean
    ): BigDecimal {
        var matchedRate = BigDecimal.ZERO
        for (slab in slabs) {
            val min = BigDecimal(slab.minNetWealthInclusive)
            val max = slab.maxNetWealthExclusive?.let { BigDecimal(it) }
            if (netWealth >= min && (max == null || netWealth < max)) {
                matchedRate = BigDecimal(slab.surchargeRatePercent)
                break
            }
        }
        if (hasMultipleVehiclesOrLargeProperty && matchedRate < BigDecimal("10")) {
            matchedRate = BigDecimal("10")
        }
        return matchedRate
    }

    fun calculateBusinessTax(
        jurisdiction: TaxJurisdiction,
        rulePack: TaxRulePack,
        request: BusinessTaxRequest
    ): CalculationOutcome<TaxCalculationOutput> = runCatching {
        RulePackValidator.validateForExecution(rulePack, requireVerified = true).getOrThrow()
        val config = json.decodeFromString<BangladeshCorporateTaxConfig>(rulePack.configurationJson)
        val scale = config.currencyScale

        val grossTurnover = RulePackValidator.requireNonNegative("Gross turnover", request.annualGrossTurnover)
            .setScale(scale, RoundingMode.HALF_UP)
        val expenses = RulePackValidator.requireNonNegative("Allowable expenses", request.allowableBusinessExpenses)
            .setScale(scale, RoundingMode.HALF_UP)
        val advancePaid = RulePackValidator.requireNonNegative("Advance corporate tax", request.advanceCorporateTaxPaid)
            .setScale(scale, RoundingMode.HALF_UP)

        val netProfit = (request.netProfitOverride?.let {
            RulePackValidator.requireNonNegative("Net profit", it)
        } ?: grossTurnover.subtract(expenses).max(BigDecimal.ZERO)).setScale(scale, RoundingMode.HALF_UP)

        val rateEntry = config.rates.firstOrNull { it.entityType == request.entityType }
            ?: throw TaxEngineException.InvalidRuleConfiguration(rulePack.id, "Unsupported entity type ${request.entityType}")

        val appliedRate = if (request.allTransactionsViaBank && rateEntry.supportsBankComplianceDiscount) {
            BigDecimal(rateEntry.bankCompliantRatePercent)
        } else {
            BigDecimal(rateEntry.standardRatePercent)
        }.setScale(2, RoundingMode.HALF_UP)

        val regularCorporateTax = DecimalMath.percentOf(netProfit, appliedRate, scale)
        val minTurnoverRate = BigDecimal(config.minimumTurnoverTaxRatePercent)
        val minimumTurnoverTax = DecimalMath.percentOf(grossTurnover, minTurnoverRate, scale)

        val minimumApplied = minimumTurnoverTax > regularCorporateTax
        val assessedTax = regularCorporateTax.max(minimumTurnoverTax).setScale(scale, RoundingMode.HALF_UP)
        val diff = assessedTax.subtract(advancePaid).setScale(scale, RoundingMode.HALF_UP)
        val finalPayable = diff.max(BigDecimal.ZERO).setScale(scale, RoundingMode.HALF_UP)
        val refundable = if (diff < BigDecimal.ZERO) diff.abs().setScale(scale, RoundingMode.HALF_UP) else BigDecimal.ZERO.setScale(scale)

        TaxCalculationOutput(
            calculationType = TaxType.BUSINESS_CORPORATE,
            jurisdictionCode = jurisdiction.countryCode,
            jurisdictionNameEn = jurisdiction.countryName,
            jurisdictionNameBn = jurisdiction.countryNameBn,
            currencyCode = jurisdiction.currencyCode,
            currencySymbol = jurisdiction.currencySymbol,
            taxYear = rulePack.taxYear,
            assessmentYear = rulePack.assessmentYear,
            rulePackId = rulePack.id,
            ruleVersion = rulePack.version,
            sourceTitle = rulePack.sourceTitle,
            sourceUrl = rulePack.sourceUrl,
            lastVerifiedAt = rulePack.lastVerifiedAt,
            verificationStatus = rulePack.verificationStatus,
            inputSummary = listOf(
                InputSummaryItem("entityType", "Entity Type", "প্রতিষ্ঠানের ধরন", rateEntry.labelEn),
                InputSummaryItem("turnover", "Annual Gross Receipts", "বার্ষিক মোট প্রাপ্তি", "${jurisdiction.currencySymbol} $grossTurnover"),
                InputSummaryItem("netProfit", "Net Taxable Profit", "করযোগ্য নিট মুনাফা", "${jurisdiction.currencySymbol} $netProfit"),
                InputSummaryItem("bankCompliant", "All Bank Transfers", "ব্যাংক চ্যানেল অনুসরণ", if (request.allTransactionsViaBank) "Yes" else "No")
            ),
            grossAmount = grossTurnover,
            exemptionsAmount = BigDecimal.ZERO.setScale(scale),
            deductionsAmount = expenses,
            taxableBase = netProfit,
            appliedBrackets = listOf(
                AppliedBracket(
                    index = 0,
                    labelEn = "${rateEntry.labelEn} ($appliedRate%)",
                    labelBn = "${rateEntry.labelBn} ($appliedRate%)",
                    lowerBound = BigDecimal.ZERO.setScale(scale),
                    upperBound = null,
                    ratePercent = appliedRate,
                    taxableInBracket = netProfit,
                    taxAmount = regularCorporateTax
                )
            ),
            grossTaxAmount = regularCorporateTax,
            taxCreditsAndRebates = BigDecimal.ZERO.setScale(scale),
            surchargeAmount = BigDecimal.ZERO.setScale(scale),
            minimumTaxApplied = minimumApplied,
            minimumTaxAmount = if (minimumApplied) minimumTurnoverTax else BigDecimal.ZERO.setScale(scale),
            taxAlreadyPaid = advancePaid,
            finalPayableAmount = finalPayable,
            refundableAmount = refundable,
            netProceedsOrTotalAmount = netProfit.subtract(assessedTax).max(BigDecimal.ZERO).setScale(scale, RoundingMode.HALF_UP),
            monthlyEstimate = finalPayable.divide(DecimalMath.TWELVE, scale, RoundingMode.HALF_UP),
            effectiveTaxRatePercent = DecimalMath.ratioPercent(assessedTax, netProfit.max(BigDecimal.ONE)),
            marginalTaxRatePercent = appliedRate,
            disclaimerEn = "Corporate tax & Section 163 minimum turnover tax computed using ${rulePack.sourceTitle}. Sector-specific SROs may adjust rates.",
            disclaimerBn = "${rulePack.sourceTitle} অনুযায়ী কর্পোরেট কর ও ন্যূনতম টার্নওভার কর হিসাব। খাতভিত্তিক এসআরও অনুযায়ী হার ভিন্ন হতে পারে।"
        )
    }.fold(
        onSuccess = { CalculationOutcome.Success(it) },
        onFailure = {
            CalculationOutcome.Failure(
                it as? TaxEngineException ?: TaxEngineException.InvalidRuleConfiguration(rulePack.id, it.message ?: "Calculation error")
            )
        }
    )

    fun calculateVat(
        jurisdiction: TaxJurisdiction,
        rulePack: TaxRulePack,
        request: VatCalculationRequest
    ): CalculationOutcome<TaxCalculationOutput> = runCatching {
        if (!request.isCustomRate) {
            RulePackValidator.validateForExecution(rulePack, requireVerified = true).getOrThrow()
        }
        val scale = 2
        val amount = RulePackValidator.requireNonNegative("Amount", request.amount).setScale(scale, RoundingMode.HALF_UP)
        val vatRate = RulePackValidator.requireValidPercentage("VAT rate", request.vatRatePercent)
        val sdRate = RulePackValidator.requireValidPercentage("Supplementary duty", request.supplementaryDutyPercent)

        val sdFactor = BigDecimal.ONE.add(sdRate.divide(DecimalMath.HUNDRED, DecimalMath.MC), DecimalMath.MC)
        val vatFactor = BigDecimal.ONE.add(vatRate.divide(DecimalMath.HUNDRED, DecimalMath.MC), DecimalMath.MC)
        val combinedMultiplier = sdFactor.multiply(vatFactor, DecimalMath.MC)

        val netAmount: BigDecimal
        val sdAmount: BigDecimal
        val vatAmount: BigDecimal
        val grossAmount: BigDecimal

        when (request.mode) {
            CalculationMode.EXCLUSIVE_TO_INCLUSIVE -> {
                netAmount = amount
                sdAmount = DecimalMath.percentOf(netAmount, sdRate, scale)
                val vatableBase = netAmount.add(sdAmount).setScale(scale, RoundingMode.HALF_UP)
                vatAmount = DecimalMath.percentOf(vatableBase, vatRate, scale)
                grossAmount = vatableBase.add(vatAmount).setScale(scale, RoundingMode.HALF_UP)
            }
            CalculationMode.INCLUSIVE_TO_EXCLUSIVE -> {
                grossAmount = amount
                netAmount = grossAmount.divide(combinedMultiplier, scale, RoundingMode.HALF_UP)
                sdAmount = DecimalMath.percentOf(netAmount, sdRate, scale)
                vatAmount = grossAmount.subtract(netAmount).subtract(sdAmount).max(BigDecimal.ZERO)
                    .setScale(scale, RoundingMode.HALF_UP)
            }
        }

        val totalTax = sdAmount.add(vatAmount).setScale(scale, RoundingMode.HALF_UP)

        TaxCalculationOutput(
            calculationType = TaxType.VAT,
            jurisdictionCode = jurisdiction.countryCode,
            jurisdictionNameEn = jurisdiction.countryName,
            jurisdictionNameBn = jurisdiction.countryNameBn,
            currencyCode = jurisdiction.currencyCode,
            currencySymbol = jurisdiction.currencySymbol,
            taxYear = rulePack.taxYear,
            assessmentYear = rulePack.assessmentYear,
            rulePackId = rulePack.id,
            ruleVersion = rulePack.version,
            sourceTitle = rulePack.sourceTitle,
            sourceUrl = rulePack.sourceUrl,
            lastVerifiedAt = rulePack.lastVerifiedAt,
            verificationStatus = rulePack.verificationStatus,
            inputSummary = listOf(
                InputSummaryItem("mode", "Calculation Mode", "হিসাবের ধরন", request.mode.name),
                InputSummaryItem("vatRate", "VAT Rate", "ভ্যাট হার", "$vatRate%"),
                InputSummaryItem("sdRate", "Supplementary Duty", "সম্পূরক শুল্ক", "$sdRate%")
            ),
            grossAmount = grossAmount,
            exemptionsAmount = BigDecimal.ZERO.setScale(scale),
            deductionsAmount = BigDecimal.ZERO.setScale(scale),
            taxableBase = netAmount,
            appliedBrackets = listOf(
                AppliedBracket(
                    index = 0,
                    labelEn = "VAT ($vatRate%)",
                    labelBn = "ভ্যাট ($vatRate%)",
                    lowerBound = BigDecimal.ZERO.setScale(scale),
                    upperBound = null,
                    ratePercent = vatRate.setScale(2, RoundingMode.HALF_UP),
                    taxableInBracket = netAmount.add(sdAmount).setScale(scale, RoundingMode.HALF_UP),
                    taxAmount = vatAmount
                )
            ),
            grossTaxAmount = totalTax,
            taxCreditsAndRebates = BigDecimal.ZERO.setScale(scale),
            surchargeAmount = BigDecimal.ZERO.setScale(scale),
            minimumTaxApplied = false,
            minimumTaxAmount = BigDecimal.ZERO.setScale(scale),
            taxAlreadyPaid = BigDecimal.ZERO.setScale(scale),
            supplementaryDutyAmount = sdAmount,
            finalPayableAmount = totalTax,
            netProceedsOrTotalAmount = if (request.mode == CalculationMode.EXCLUSIVE_TO_INCLUSIVE) grossAmount else netAmount,
            monthlyEstimate = totalTax,
            effectiveTaxRatePercent = DecimalMath.ratioPercent(totalTax, netAmount),
            marginalTaxRatePercent = vatRate.setScale(2, RoundingMode.HALF_UP),
            disclaimerEn = "Calculated per ${rulePack.sourceTitle}. Verify HS-code specific exemptions or SROs before Mushak filing.",
            disclaimerBn = "${rulePack.sourceTitle} অনুযায়ী হিসাবকৃত। মূসক দাখিলের আগে পণ্য/সেবার নির্ধারিত এসআরও যাচাই করুন।"
        )
    }.fold(
        onSuccess = { CalculationOutcome.Success(it) },
        onFailure = {
            CalculationOutcome.Failure(
                it as? TaxEngineException ?: TaxEngineException.InvalidRuleConfiguration(rulePack.id, it.message ?: "Calculation error")
            )
        }
    )

    fun calculateWithholding(
        jurisdiction: TaxJurisdiction,
        rulePack: TaxRulePack,
        request: WithholdingTaxRequest
    ): CalculationOutcome<TaxCalculationOutput> = runCatching {
        RulePackValidator.validateForExecution(rulePack, requireVerified = true).getOrThrow()
        val scale = 2
        val grossInvoice = RulePackValidator.requireNonNegative("Gross invoice amount", request.grossInvoiceAmount)
            .setScale(scale, RoundingMode.HALF_UP)
        val baseTdsRate = RulePackValidator.requireValidPercentage("TDS rate", request.tdsRatePercent)
        val vdsRate = RulePackValidator.requireValidPercentage("VDS rate", request.vdsRatePercent)

        val effectiveTdsRate = if (!request.applyTds) {
            BigDecimal.ZERO
        } else if (request.hasValidTinAndPsr) {
            baseTdsRate
        } else {
            // 50% higher withholding when TIN/PSR is missing per Income Tax Act 2023
            baseTdsRate.multiply(BigDecimal("1.5"), DecimalMath.MC).min(DecimalMath.HUNDRED)
        }.setScale(2, RoundingMode.HALF_UP)

        val effectiveVdsRate = if (request.applyVds) vdsRate.setScale(2, RoundingMode.HALF_UP) else BigDecimal.ZERO.setScale(2)

        val tdsAmount = DecimalMath.percentOf(grossInvoice, effectiveTdsRate, scale)
        val vdsAmount = DecimalMath.percentOf(grossInvoice, effectiveVdsRate, scale)
        val totalWithheld = tdsAmount.add(vdsAmount).setScale(scale, RoundingMode.HALF_UP)
        val netPayableToVendor = grossInvoice.subtract(totalWithheld).max(BigDecimal.ZERO)
            .setScale(scale, RoundingMode.HALF_UP)

        val brackets = buildList {
            if (request.applyTds) {
                add(
                    AppliedBracket(
                        index = 0,
                        labelEn = "TDS Deduction ($effectiveTdsRate%)",
                        labelBn = "উৎসে আয়কর কর্তন ($effectiveTdsRate%)",
                        lowerBound = BigDecimal.ZERO.setScale(scale),
                        upperBound = null,
                        ratePercent = effectiveTdsRate,
                        taxableInBracket = grossInvoice,
                        taxAmount = tdsAmount
                    )
                )
            }
            if (request.applyVds) {
                add(
                    AppliedBracket(
                        index = size,
                        labelEn = "VDS Deduction ($effectiveVdsRate%)",
                        labelBn = "উৎসে ভ্যাট কর্তন ($effectiveVdsRate%)",
                        lowerBound = BigDecimal.ZERO.setScale(scale),
                        upperBound = null,
                        ratePercent = effectiveVdsRate,
                        taxableInBracket = grossInvoice,
                        taxAmount = vdsAmount
                    )
                )
            }
        }

        TaxCalculationOutput(
            calculationType = TaxType.WITHHOLDING,
            jurisdictionCode = jurisdiction.countryCode,
            jurisdictionNameEn = jurisdiction.countryName,
            jurisdictionNameBn = jurisdiction.countryNameBn,
            currencyCode = jurisdiction.currencyCode,
            currencySymbol = jurisdiction.currencySymbol,
            taxYear = rulePack.taxYear,
            assessmentYear = rulePack.assessmentYear,
            rulePackId = rulePack.id,
            ruleVersion = rulePack.version,
            sourceTitle = rulePack.sourceTitle,
            sourceUrl = rulePack.sourceUrl,
            lastVerifiedAt = rulePack.lastVerifiedAt,
            verificationStatus = rulePack.verificationStatus,
            inputSummary = listOf(
                InputSummaryItem("grossInvoice", "Gross Invoice", "মোট বিল", "${jurisdiction.currencySymbol} $grossInvoice"),
                InputSummaryItem("tdsRate", "Effective TDS Rate", "কার্যকর টিডিএস হার", "$effectiveTdsRate%"),
                InputSummaryItem("vdsRate", "Effective VDS Rate", "কার্যকর ভিডিএস হার", "$effectiveVdsRate%"),
                InputSummaryItem("tinPsr", "TIN & PSR Valid", "টিআইএন/পিএসআর যাচাইকৃত", if (request.hasValidTinAndPsr) "Yes" else "No (+50% TDS)")
            ),
            grossAmount = grossInvoice,
            exemptionsAmount = BigDecimal.ZERO.setScale(scale),
            deductionsAmount = vdsAmount,
            taxableBase = grossInvoice,
            appliedBrackets = brackets,
            grossTaxAmount = totalWithheld,
            taxCreditsAndRebates = BigDecimal.ZERO.setScale(scale),
            surchargeAmount = BigDecimal.ZERO.setScale(scale),
            minimumTaxApplied = false,
            minimumTaxAmount = BigDecimal.ZERO.setScale(scale),
            taxAlreadyPaid = BigDecimal.ZERO.setScale(scale),
            supplementaryDutyAmount = vdsAmount,
            finalPayableAmount = totalWithheld,
            netProceedsOrTotalAmount = netPayableToVendor,
            monthlyEstimate = totalWithheld,
            effectiveTaxRatePercent = DecimalMath.ratioPercent(totalWithheld, grossInvoice),
            marginalTaxRatePercent = effectiveTdsRate.add(effectiveVdsRate).setScale(2, RoundingMode.HALF_UP),
            disclaimerEn = "Treasury deposit summary per ${rulePack.sourceTitle}. Always confirm payee PSR/exemptions before challan deposit.",
            disclaimerBn = "${rulePack.sourceTitle} অনুযায়ী উৎসে কর কর্তনের সারসংক্ষেপ। চালান জমার পূর্বে প্রাপকের পিএসআর যাচাই করুন।"
        )
    }.fold(
        onSuccess = { CalculationOutcome.Success(it) },
        onFailure = {
            CalculationOutcome.Failure(
                it as? TaxEngineException ?: TaxEngineException.InvalidRuleConfiguration(rulePack.id, it.message ?: "Calculation error")
            )
        }
    )
}
