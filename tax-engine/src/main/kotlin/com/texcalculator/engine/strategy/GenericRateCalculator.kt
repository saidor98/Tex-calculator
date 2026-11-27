package com.texcalculator.engine.strategy

import com.texcalculator.engine.model.*
import com.texcalculator.engine.validation.RulePackValidator
import java.math.BigDecimal
import java.math.RoundingMode

class GenericRateCalculator {
    fun calculate(request: IndirectTaxRequest): CalculationOutcome<TaxCalculationOutput> = runCatching {
        val scale = 2
        val amount = RulePackValidator.requireNonNegative("Amount", request.amount).setScale(scale, RoundingMode.HALF_UP)
        val primaryRate = RulePackValidator.requireValidPercentage("Tax rate", request.primaryRatePercent)
        val surtaxRate = RulePackValidator.requireValidPercentage("Local surtax", request.localSurtaxPercent)
        val combinedRate = primaryRate.add(surtaxRate)
        if (combinedRate > DecimalMath.HUNDRED) {
            throw TaxEngineException.InvalidInput("Combined rate", "Combined tax rate cannot exceed 100%.")
        }

        val netAmount: BigDecimal
        val primaryTax: BigDecimal
        val surtaxAmount: BigDecimal
        val grossAmount: BigDecimal

        when (request.mode) {
            CalculationMode.EXCLUSIVE_TO_INCLUSIVE -> {
                netAmount = amount
                primaryTax = DecimalMath.percentOf(netAmount, primaryRate, scale)
                surtaxAmount = DecimalMath.percentOf(netAmount, surtaxRate, scale)
                grossAmount = netAmount.add(primaryTax).add(surtaxAmount).setScale(scale, RoundingMode.HALF_UP)
            }
            CalculationMode.INCLUSIVE_TO_EXCLUSIVE -> {
                grossAmount = amount
                val divisor = BigDecimal.ONE.add(combinedRate.divide(DecimalMath.HUNDRED, DecimalMath.MC), DecimalMath.MC)
                netAmount = grossAmount.divide(divisor, scale, RoundingMode.HALF_UP)
                primaryTax = DecimalMath.percentOf(netAmount, primaryRate, scale)
                surtaxAmount = grossAmount.subtract(netAmount).subtract(primaryTax).max(BigDecimal.ZERO)
                    .setScale(scale, RoundingMode.HALF_UP)
            }
        }

        val totalTax = primaryTax.add(surtaxAmount).setScale(scale, RoundingMode.HALF_UP)
        val brackets = buildList {
            add(
                AppliedBracket(
                    index = 0,
                    labelEn = "Primary Rate (${primaryRate.setScale(2, RoundingMode.HALF_UP)}%)",
                    labelBn = "মূল কর হার (${primaryRate.setScale(2, RoundingMode.HALF_UP)}%)",
                    lowerBound = BigDecimal.ZERO.setScale(scale),
                    upperBound = null,
                    ratePercent = primaryRate.setScale(2, RoundingMode.HALF_UP),
                    taxableInBracket = netAmount,
                    taxAmount = primaryTax
                )
            )
            if (surtaxRate > BigDecimal.ZERO) {
                add(
                    AppliedBracket(
                        index = 1,
                        labelEn = "Local Surtax (${surtaxRate.setScale(2, RoundingMode.HALF_UP)}%)",
                        labelBn = "স্থানীয় সারচার্জ (${surtaxRate.setScale(2, RoundingMode.HALF_UP)}%)",
                        lowerBound = BigDecimal.ZERO.setScale(scale),
                        upperBound = null,
                        ratePercent = surtaxRate.setScale(2, RoundingMode.HALF_UP),
                        taxableInBracket = netAmount,
                        taxAmount = surtaxAmount
                    )
                )
            }
        }

        TaxCalculationOutput(
            calculationType = request.taxType,
            jurisdictionCode = request.jurisdictionCode,
            jurisdictionNameEn = "Custom Rate (${request.jurisdictionCode})",
            jurisdictionNameBn = "কাস্টম হার (${request.jurisdictionCode})",
            currencyCode = request.currencyCode,
            currencySymbol = request.currencySymbol,
            taxYear = request.taxYear,
            assessmentYear = request.taxYear,
            rulePackId = "custom-${request.taxType.name.lowercase()}",
            ruleVersion = "custom-user-rate",
            sourceTitle = "User-Entered Rate Formula",
            sourceUrl = "https://nbr.gov.bd/",
            lastVerifiedAt = "2026-11-26",
            verificationStatus = VerificationStatus.VERIFIED,
            inputSummary = listOf(
                InputSummaryItem("mode", "Mode", "ধরন", request.mode.name),
                InputSummaryItem("rate", "Combined Rate", "মোট কর হার", "${combinedRate.setScale(2, RoundingMode.HALF_UP)}%")
            ),
            grossAmount = grossAmount,
            exemptionsAmount = BigDecimal.ZERO.setScale(scale),
            deductionsAmount = BigDecimal.ZERO.setScale(scale),
            taxableBase = netAmount,
            appliedBrackets = brackets,
            grossTaxAmount = totalTax,
            taxCreditsAndRebates = BigDecimal.ZERO.setScale(scale),
            surchargeAmount = surtaxAmount,
            minimumTaxApplied = false,
            minimumTaxAmount = BigDecimal.ZERO.setScale(scale),
            taxAlreadyPaid = BigDecimal.ZERO.setScale(scale),
            finalPayableAmount = totalTax,
            netProceedsOrTotalAmount = if (request.mode == CalculationMode.EXCLUSIVE_TO_INCLUSIVE) grossAmount else netAmount,
            monthlyEstimate = totalTax,
            effectiveTaxRatePercent = DecimalMath.ratioPercent(totalTax, grossAmount.max(BigDecimal.ONE)),
            marginalTaxRatePercent = combinedRate.setScale(2, RoundingMode.HALF_UP),
            disclaimerEn = "Computed using user-supplied rate (${combinedRate.setScale(2, RoundingMode.HALF_UP)}%). Verify applicable statutory rate for your jurisdiction.",
            disclaimerBn = "ব্যবহারকারীর প্রদত্ত হার (${combinedRate.setScale(2, RoundingMode.HALF_UP)}%) অনুযায়ী হিসাবকৃত। প্রযোজ্য সরকারি হার যাচাই করুন।"
        )
    }.fold(
        onSuccess = { CalculationOutcome.Success(it) },
        onFailure = {
            CalculationOutcome.Failure(
                it as? TaxEngineException ?: TaxEngineException.InvalidInput("Input", it.message ?: "Invalid input")
            )
        }
    )
}
