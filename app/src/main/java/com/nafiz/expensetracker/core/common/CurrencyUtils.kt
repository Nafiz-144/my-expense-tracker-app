package com.nafiz.expensetracker.core.common

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

object CurrencyUtils {

    private val bdtFormatSymbols = DecimalFormatSymbols(Locale("en", "IN"))

    /**
     * Format integer poisha into Bangladeshi Taka (৳).
     * All internal monetary arithmetic uses integer poisha (1 BDT = 100 poisha).
     */
    fun formatBDT(
        paisa: Long,
        showDecimals: Boolean? = null,
        includeSign: Boolean = false,
        compact: Boolean = false
    ): String {
        val isNegative = paisa < 0L
        val absPaisa = abs(paisa)
        val taka = absPaisa / 100.0

        val formattedNumber = if (compact && taka >= 1000.0) {
            when {
                taka >= 10_000_000.0 -> "${trimTrailingZero(taka / 10_000_000.0)}Cr"
                taka >= 100_000.0 -> "${trimTrailingZero(taka / 100_000.0)}L"
                else -> "${trimTrailingZero(taka / 1000.0)}k"
            }
        } else {
            val hasRemainder = absPaisa % 100L != 0L
            val useDecimals = showDecimals ?: hasRemainder
            val pattern = if (useDecimals) "#,##,##0.00" else "#,##,##0"
            DecimalFormat(pattern, bdtFormatSymbols).format(taka)
        }

        return when {
            isNegative -> "-${Constants.CURRENCY_SYMBOL}$formattedNumber"
            includeSign && paisa > 0L -> "+${Constants.CURRENCY_SYMBOL}$formattedNumber"
            else -> "${Constants.CURRENCY_SYMBOL}$formattedNumber"
        }
    }

    private fun trimTrailingZero(value: Double): String {
        val rounded = String.format(Locale.US, "%.1f", value)
        return if (rounded.endsWith(".0")) rounded.dropLast(2) else rounded
    }

    /**
     * Parse a user-entered Taka string (e.g., "1,250.50" or "500") into integer poisha.
     * Returns null if invalid or <= 0.
     */
    fun parseTakaToPaisa(input: String): Long? {
        val cleaned = input.replace(",", "").replace(Constants.CURRENCY_SYMBOL, "").trim()
        val regex = Regex("^\\d+(\\.\\d{1,2})?$")
        if (!regex.matches(cleaned)) return null

        val parts = cleaned.split(".")
        val wholePart = parts[0].toLongOrNull() ?: return null
        val decimalPart = if (parts.size > 1) parts[1].padEnd(2, '0') else "00"
        val fractionalPaisa = decimalPart.toLongOrNull() ?: return null

        if (wholePart > Long.MAX_VALUE / 100L) return null
        val totalPaisa = wholePart * 100L + fractionalPaisa
        return if (totalPaisa > 0L) totalPaisa else null
    }

    /**
     * Convert integer poisha to an editable Taka string without currency symbol.
     */
    fun paisaToTakaInput(paisa: Long): String {
        val absPaisa = abs(paisa)
        val whole = absPaisa / 100L
        val remainder = absPaisa % 100L
        return if (remainder == 0L) {
            whole.toString()
        } else {
            "$whole.${remainder.toString().padStart(2, '0')}"
        }
    }
}
