package com.texcalculator.app.domain.format

import com.texcalculator.app.data.preferences.AppLanguage
import com.texcalculator.app.data.preferences.NumberFormatStyle
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MoneyFormatter {
    private val bengaliDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun formatAmount(
        amount: BigDecimal,
        currencySymbol: String,
        style: NumberFormatStyle,
        language: AppLanguage,
        scale: Int = 2
    ): String {
        val scaled = amount.setScale(scale, RoundingMode.HALF_UP)
        val isNegative = scaled < BigDecimal.ZERO
        val absStr = scaled.abs().toPlainString()
        val parts = absStr.split(".")
        val intPart = parts[0]
        val fracPart = parts.getOrNull(1)

        val groupedInt = when (style) {
            NumberFormatStyle.SOUTH_ASIAN -> groupSouthAsian(intPart)
            NumberFormatStyle.INTERNATIONAL -> groupInternational(intPart)
        }
        val raw = buildString {
            if (isNegative) append("-")
            append(currencySymbol)
            append(" ")
            append(groupedInt)
            if (!fracPart.isNullOrEmpty()) {
                append(".")
                append(fracPart)
            }
        }
        return localizeDigits(raw, language)
    }

    fun formatPercent(ratePercent: BigDecimal, language: AppLanguage): String {
        val raw = "${ratePercent.setScale(2, RoundingMode.HALF_UP).toPlainString()}%"
        return localizeDigits(raw, language)
    }

    fun localizeDigits(input: String, language: AppLanguage): String {
        if (language != AppLanguage.BENGALI) return input
        val out = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                out.append(bengaliDigits[ch - '0'])
            } else {
                out.append(ch)
            }
        }
        return out.toString()
    }

    fun formatTimestamp(epochMillis: Long, language: AppLanguage): String {
        val locale = if (language == AppLanguage.BENGALI) Locale("bn", "BD") else Locale.US
        val pattern = "dd MMM yyyy, hh:mm a"
        val formatted = SimpleDateFormat(pattern, locale).format(Date(epochMillis))
        return localizeDigits(formatted, language)
    }

    private fun groupSouthAsian(digits: String): String {
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        var rest = digits.dropLast(3)
        val groups = mutableListOf<String>()
        while (rest.length > 2) {
            groups.add(rest.takeLast(2))
            rest = rest.dropLast(2)
        }
        if (rest.isNotEmpty()) groups.add(rest)
        return groups.reversed().joinToString(",") + "," + lastThree
    }

    private fun groupInternational(digits: String): String {
        if (digits.length <= 3) return digits
        val sb = StringBuilder()
        var count = 0
        for (i in digits.length - 1 downTo 0) {
            sb.append(digits[i])
            count++
            if (count % 3 == 0 && i != 0) {
                sb.append(',')
            }
        }
        return sb.reverse().toString()
    }
}
