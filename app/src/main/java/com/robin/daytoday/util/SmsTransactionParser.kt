package com.robin.daytoday.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest
import java.util.Locale

/** A transaction detected in a bank / mobile financial service SMS alert. */
data class ParsedSmsTransaction(
    val amountMinor: Long,
    val isIncome: Boolean,
    val description: String,
    val categoryHint: String?
)

/**
 * Dependency-free parser for transaction alert SMS (bKash, Nagad, Rocket and
 * bank debit/credit alerts). It deliberately ignores OTPs, requests, promos and
 * failed transactions so only completed money movements become entries.
 */
object SmsTransactionParser {

    private val amountAfterCurrency = Regex(
        "(?i)(?:tk|taka|bdt|\u09F3)\\s*[:.\\-]?\\s*(\\d[\\d,]*(?:\\.\\d{1,2})?)"
    )
    private val amountBeforeCurrency = Regex(
        "(?i)(\\d[\\d,]*(?:\\.\\d{1,2})?)\\s*(?:tk|taka|bdt|/=)"
    )
    private val whitespace = Regex("\\s+")

    private val skipWords = listOf(
        "otp", "one time password", "one-time password", "verification code",
        "passcode", "password", "requested", "payment request", "money request"
    )
    private val failureWords = listOf(
        "failed", "unsuccessful", "not successful", "declined", "insufficient",
        "cancelled", "canceled", "reversed", "reversal"
    )
    private val creditWords = listOf(
        "received", "receive", "deposited", "deposit", "cash in", "refund",
        "refunded", "salary"
    )
    private val debitWords = listOf(
        "spent", "paid", "payment", "sent", "send money", "cash out",
        "cash withdrawal", "withdrawn", "withdraw", "purchase", "transferred",
        "transfer to", "recharged", "recharge", "bill pay"
    )
    private val billWords = listOf(
        "electric", "electricity", "gas bill", "water bill", "internet",
        "broadband", "wifi", "bill", "recharge"
    )

    fun parse(body: String, sender: String = ""): ParsedSmsTransaction? {
        val original = body.replace(whitespace, " ").trim()
        if (original.length < 8) return null
        val text = normalize(original)
        if (skipWords.any { text.contains(it) }) return null
        if (failureWords.any { text.contains(it) }) return null

        val amountMinor = extractAmount(text) ?: return null
        val isIncome = detectIncome(text) ?: return null
        val categoryHint = if (billWords.any { text.contains(it) }) "Bills" else null
        return ParsedSmsTransaction(
            amountMinor = amountMinor,
            isIncome = isIncome,
            description = original.take(300),
            categoryHint = categoryHint
        )
    }

    /** Stable id stored in `importBatch` so the same SMS is never added twice. */
    fun batchId(sender: String, body: String): String {
        val key = sender.trim().lowercase(Locale.ROOT) + "|" + normalize(body)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(key.toByteArray(Charsets.UTF_8))
        val hex = buildString(digest.size * 2) {
            digest.forEach { byte ->
                val value = byte.toInt() and 0xFF
                append("0123456789abcdef"[value ushr 4])
                append("0123456789abcdef"[value and 0x0F])
            }
        }
        return "sms:" + hex.take(28)
    }

    private fun normalize(text: String): String =
        Money.toAsciiDigits(text).replace(whitespace, " ").trim().lowercase(Locale.ROOT)

    private fun extractAmount(text: String): Long? {
        val candidates = buildList {
            amountAfterCurrency.findAll(text).forEach {
                add(it.range.first to it.groupValues[1])
            }
            amountBeforeCurrency.findAll(text).forEach {
                add(it.range.first to it.groupValues[1])
            }
        }.sortedBy { it.first }

        for ((_, raw) in candidates) {
            val cleaned = raw.replace(",", "")
            val value = runCatching { BigDecimal(cleaned) }.getOrNull() ?: continue
            if (value <= BigDecimal.ZERO || value > BigDecimal("1000000000")) continue
            val minor = runCatching {
                value.multiply(BigDecimal(100))
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValueExact()
            }.getOrNull() ?: continue
            if (minor > 0L) return minor
        }
        return null
    }

    private fun detectIncome(text: String): Boolean? {
        val debited = text.indexOf("debited").takeIf { it >= 0 }
        val credited = text.indexOf("credited").takeIf { it >= 0 }
        if (debited != null || credited != null) {
            return when {
                debited != null && credited != null -> credited < debited
                credited != null -> true
                else -> false
            }
        }

        val creditIndex = firstIndexOfAny(text, creditWords)
        val debitIndex = firstIndexOfAny(text, debitWords)
        return when {
            creditIndex == null && debitIndex == null -> null
            creditIndex == null -> false
            debitIndex == null -> true
            else -> creditIndex < debitIndex
        }
    }

    private fun firstIndexOfAny(text: String, words: List<String>): Int? =
        words.map { text.indexOf(it) }.filter { it >= 0 }.minOrNull()
}
