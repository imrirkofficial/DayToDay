package com.robin.daytoday.util

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * Money helpers. Values are always handled as minor units (poisha) in storage
 * and only converted to a display string at the edge.
 */
object Money {

    fun format(amountMinor: Long, symbol: String): String {
        val major = amountMinor / 100.0
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return "$symbol${formatter.format(major)}"
    }

    fun formatSigned(amountMinor: Long, symbol: String): String = when {
        amountMinor < 0L -> "-${format(-amountMinor, symbol)}"
        amountMinor > 0L -> "+${format(amountMinor, symbol)}"
        else -> format(0L, symbol)
    }

    fun formatPlain(amountMinor: Long): String {
        val major = amountMinor / 100.0
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
            isGroupingUsed = false
        }
        return formatter.format(major)
    }

    /** Parses user text such as "12.5" into 1250 minor units. */
    fun parseToMinor(text: String): Long {
        val cleaned = text.trim().replace(",", "")
        if (cleaned.isEmpty()) return 0L
        val value = cleaned.toDoubleOrNull() ?: return 0L
        return Math.round(value * 100.0)
    }

    val supportedSymbols = listOf("\u09F3", "$", "\u20AC", "\u20B9", "\u00A3")
}

fun currencySymbolFor(code: String): String = try {
    Currency.getInstance(code).symbol
} catch (_: Exception) {
    code
}
