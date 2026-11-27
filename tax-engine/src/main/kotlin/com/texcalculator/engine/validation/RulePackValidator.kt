package com.texcalculator.engine.validation

import com.texcalculator.engine.model.TaxEngineException
import com.texcalculator.engine.model.TaxRulePack
import com.texcalculator.engine.model.VerificationStatus
import java.math.BigDecimal
import java.security.MessageDigest

object RulePackValidator {
    private val HUNDRED = BigDecimal("100")

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun validateForExecution(rulePack: TaxRulePack, requireVerified: Boolean = true): Result<Unit> {
        if (requireVerified && rulePack.verificationStatus != VerificationStatus.VERIFIED &&
            rulePack.verificationStatus != VerificationStatus.ARCHIVED
        ) {
            return Result.failure(
                TaxEngineException.UnverifiedRulePack(rulePack.id, rulePack.verificationStatus)
            )
        }
        if (rulePack.sourceUrl.isBlank() || !rulePack.sourceUrl.startsWith("https://")) {
            return Result.failure(
                TaxEngineException.InvalidRuleConfiguration(rulePack.id, "Official HTTPS source URL is required.")
            )
        }
        if (rulePack.sourceTitle.isBlank()) {
            return Result.failure(
                TaxEngineException.InvalidRuleConfiguration(rulePack.id, "Source title is required.")
            )
        }
        if (rulePack.configurationJson.isBlank()) {
            return Result.failure(
                TaxEngineException.InvalidRuleConfiguration(rulePack.id, "Configuration JSON cannot be empty.")
            )
        }
        if (rulePack.sha256Checksum.isNotBlank()) {
            val actual = sha256Hex(rulePack.configurationJson)
            if (!actual.equals(rulePack.sha256Checksum, ignoreCase = true)) {
                return Result.failure(
                    TaxEngineException.InvalidRuleConfiguration(
                        rulePack.id,
                        "Rule pack integrity checksum mismatch."
                    )
                )
            }
        }
        return Result.success(Unit)
    }

    fun requireNonNegative(field: String, value: BigDecimal): BigDecimal {
        if (value < BigDecimal.ZERO) {
            throw TaxEngineException.InvalidInput(field, "Value cannot be negative.")
        }
        return value
    }

    fun requireValidPercentage(field: String, ratePercent: BigDecimal): BigDecimal {
        if (ratePercent < BigDecimal.ZERO || ratePercent > HUNDRED) {
            throw TaxEngineException.InvalidInput(field, "Percentage must be between 0 and 100.")
        }
        return ratePercent
    }
}
