package com.texcalculator.engine

import com.texcalculator.engine.model.*
import com.texcalculator.engine.strategy.BangladeshTaxStrategy
import com.texcalculator.engine.strategy.GenericRateCalculator

class TaxCalculationEngine(
    private val bangladeshStrategy: BangladeshTaxStrategy = BangladeshTaxStrategy(),
    private val genericRateCalculator: GenericRateCalculator = GenericRateCalculator()
) {
    fun calculatePersonalIncomeTax(
        jurisdiction: TaxJurisdiction,
        rulePack: TaxRulePack?,
        request: PersonalIncomeTaxRequest
    ): CalculationOutcome<TaxCalculationOutput> {
        if (!jurisdiction.isEnabled || jurisdiction.verificationStatus != VerificationStatus.VERIFIED) {
            return CalculationOutcome.Failure(TaxEngineException.UnsupportedJurisdiction(jurisdiction.countryCode))
        }
        if (rulePack == null) {
            return CalculationOutcome.Failure(
                TaxEngineException.UnsupportedJurisdiction("${jurisdiction.countryCode} (${request.taxYear})")
            )
        }
        return when (jurisdiction.countryCode) {
            "BD" -> bangladeshStrategy.calculatePersonalIncomeTax(jurisdiction, rulePack, request)
            else -> CalculationOutcome.Failure(TaxEngineException.UnsupportedJurisdiction(jurisdiction.countryCode))
        }
    }

    fun calculateBusinessTax(
        jurisdiction: TaxJurisdiction,
        rulePack: TaxRulePack?,
        request: BusinessTaxRequest
    ): CalculationOutcome<TaxCalculationOutput> {
        if (!jurisdiction.isEnabled || jurisdiction.verificationStatus != VerificationStatus.VERIFIED) {
            return CalculationOutcome.Failure(TaxEngineException.UnsupportedJurisdiction(jurisdiction.countryCode))
        }
        if (rulePack == null) {
            return CalculationOutcome.Failure(
                TaxEngineException.UnsupportedJurisdiction("${jurisdiction.countryCode} (${request.taxYear})")
            )
        }
        return when (jurisdiction.countryCode) {
            "BD" -> bangladeshStrategy.calculateBusinessTax(jurisdiction, rulePack, request)
            else -> CalculationOutcome.Failure(TaxEngineException.UnsupportedJurisdiction(jurisdiction.countryCode))
        }
    }

    fun calculateVat(
        jurisdiction: TaxJurisdiction,
        rulePack: TaxRulePack?,
        request: VatCalculationRequest
    ): CalculationOutcome<TaxCalculationOutput> {
        if (!request.isCustomRate && (!jurisdiction.isEnabled || jurisdiction.verificationStatus != VerificationStatus.VERIFIED)) {
            return CalculationOutcome.Failure(TaxEngineException.UnsupportedJurisdiction(jurisdiction.countryCode))
        }
        if (rulePack == null) {
            return CalculationOutcome.Failure(
                TaxEngineException.UnsupportedJurisdiction("${jurisdiction.countryCode} (${request.taxYear})")
            )
        }
        return when {
            jurisdiction.countryCode == "BD" -> bangladeshStrategy.calculateVat(jurisdiction, rulePack, request)
            request.isCustomRate -> genericRateCalculator.calculate(
                IndirectTaxRequest(
                    taxType = TaxType.VAT,
                    jurisdictionCode = jurisdiction.countryCode,
                    currencyCode = jurisdiction.currencyCode,
                    currencySymbol = jurisdiction.currencySymbol,
                    mode = request.mode,
                    amount = request.amount,
                    primaryRatePercent = request.vatRatePercent,
                    localSurtaxPercent = request.supplementaryDutyPercent
                )
            )
            else -> CalculationOutcome.Failure(TaxEngineException.UnsupportedJurisdiction(jurisdiction.countryCode))
        }
    }

    fun calculateWithholding(
        jurisdiction: TaxJurisdiction,
        rulePack: TaxRulePack?,
        request: WithholdingTaxRequest
    ): CalculationOutcome<TaxCalculationOutput> {
        if (!jurisdiction.isEnabled || jurisdiction.verificationStatus != VerificationStatus.VERIFIED) {
            return CalculationOutcome.Failure(TaxEngineException.UnsupportedJurisdiction(jurisdiction.countryCode))
        }
        if (rulePack == null) {
            return CalculationOutcome.Failure(
                TaxEngineException.UnsupportedJurisdiction("${jurisdiction.countryCode} (${request.taxYear})")
            )
        }
        return when (jurisdiction.countryCode) {
            "BD" -> bangladeshStrategy.calculateWithholding(jurisdiction, rulePack, request)
            else -> CalculationOutcome.Failure(TaxEngineException.UnsupportedJurisdiction(jurisdiction.countryCode))
        }
    }

    fun calculateIndirectCustom(request: IndirectTaxRequest): CalculationOutcome<TaxCalculationOutput> {
        return genericRateCalculator.calculate(request)
    }
}
