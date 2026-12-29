package com.robin.daytoday.util

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * Money helpers. Values are always handled as minor units (poisha) in storage
 * and only converted to a display string at the edge.
 */
object Money {

    fun format(amountMinor: Long, symbol: String, bengaliDigits: Boolean = false): String {
        val major = amountMinor / 100.0
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        val text = "$symbol${formatter.format(major)}"
        return if (bengaliDigits) toBengaliDigits(text) else text
    }

    fun formatSigned(
        amountMinor: Long,
        symbol: String,
        bengaliDigits: Boolean = false
    ): String = when {
        amountMinor < 0L -> "-${format(-amountMinor, symbol, bengaliDigits)}"
        amountMinor > 0L -> "+${format(amountMinor, symbol, bengaliDigits)}"
        else -> format(0L, symbol, bengaliDigits)
    }

    /** Plain machine readable amount used in CSV files and prefilled input fields. */
    fun formatPlain(amountMinor: Long): String {
        val major = amountMinor / 100.0
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
            isGroupingUsed = false
        }
        return formatter.format(major)
    }

    /** Parses user text such as "12.5" (Bengali or ASCII digits) into 1250 minor units. */
    fun parseToMinor(text: String): Long {
        val cleaned = toAsciiDigits(text).trim().replace(",", "")
        if (cleaned.isEmpty()) return 0L
        val value = cleaned.toDoubleOrNull() ?: return 0L
        return Math.round(value * 100.0)
    }

    /** Converts every ASCII digit in [text] to its Bengali counterpart. */
    fun toBengaliDigits(text: String): String = buildString(text.length) {
        text.forEach { ch ->
            append(if (ch in '0'..'9') '\u09E6' + (ch - '0') else ch)
        }
    }

    /** Converts Bengali digits (০-৯) in [text] back to ASCII digits. */
    fun toAsciiDigits(text: String): String = buildString(text.length) {
        text.forEach { ch ->
            append(if (ch in '\u09E6'..'\u09EF') '0' + (ch - '\u09E6') else ch)
        }
    }

    val supportedSymbols = listOf("\u09F3", "$", "\u20AC", "\u20B9", "\u00A3")
}

fun currencySymbolFor(code: String): String = try {
    Currency.getInstance(code).symbol
} catch (_: Exception) {
    code
}
