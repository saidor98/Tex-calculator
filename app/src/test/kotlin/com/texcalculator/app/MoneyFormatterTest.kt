package com.texcalculator.app.domain.format

import com.texcalculator.app.data.preferences.AppLanguage
import com.texcalculator.app.data.preferences.NumberFormatStyle
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class MoneyFormatterTest {
    @Test
    fun `formats south asian lakh and crore grouping in English and Bengali`() {
        val amount = BigDecimal("1250000.00")
        assertEquals(
            "৳ 12,50,000.00",
            MoneyFormatter.formatAmount(amount, "৳", NumberFormatStyle.SOUTH_ASIAN, AppLanguage.ENGLISH)
        )
        assertEquals(
            "৳ ১২,৫০,০০০.০০",
            MoneyFormatter.formatAmount(amount, "৳", NumberFormatStyle.SOUTH_ASIAN, AppLanguage.BENGALI)
        )
    }

    @Test
    fun `formats international grouping correctly`() {
        val amount = BigDecimal("1250000.5")
        assertEquals(
            "$ 1,250,000.50",
            MoneyFormatter.formatAmount(amount, "$", NumberFormatStyle.INTERNATIONAL, AppLanguage.ENGLISH)
        )
    }
}
