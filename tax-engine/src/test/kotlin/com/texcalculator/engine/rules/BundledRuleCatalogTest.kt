package com.texcalculator.engine.rules

import com.texcalculator.engine.model.VerificationStatus
import com.texcalculator.engine.validation.RulePackValidator
import org.junit.Assert.*
import org.junit.Test

class BundledRuleCatalogTest {
    @Test
    fun `all bundled rule packs pass integrity and source validation`() {
        assertTrue(BundledRuleCatalog.rulePacks.isNotEmpty())
        BundledRuleCatalog.rulePacks.forEach { pack ->
            val validation = RulePackValidator.validateForExecution(pack, requireVerified = true)
            assertTrue("Pack ${pack.id} failed: ${validation.exceptionOrNull()?.message}", validation.isSuccess)
            assertTrue(pack.sourceUrl.startsWith("https://nbr.gov.bd/"))
        }
    }

    @Test
    fun `unverified international jurisdictions remain disabled`() {
        val nonBd = BundledRuleCatalog.jurisdictions.filter { it.countryCode != "BD" }
        assertTrue(nonBd.isNotEmpty())
        nonBd.forEach { j ->
            assertFalse("${j.countryCode} must remain disabled until verified", j.isEnabled)
            assertNotEquals(VerificationStatus.VERIFIED, j.verificationStatus)
        }
    }
}
