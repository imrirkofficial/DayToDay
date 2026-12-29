package com.robin.daytoday.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

/** One row from a Day to Day Expenses CSV conversion. */
data class ImportedTransaction(
    val date: LocalDate,
    val isIncome: Boolean,
    val category: String,
    val amountMinor: Long,
    val purpose: String,
    val description: String,
    val account: String
)

class CsvImportException(message: String) : Exception(message)

/**
 * Parser for the CSV produced by `tools/convert_day_to_day_xls.py` (and for
 * DayToDay's own CSV export). It is dependency free so the app stays small.
 *
 * Expected columns (header names are matched case-insensitively):
 * `Date, Type, Category, Amount, Purpose, Description, Account`.
 */
object DayToDayCsvImport {

    private val isoDate = DateTimeFormatter.ISO_LOCAL_DATE
    private val dayFirstDash = DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ROOT)
    private val dayFirstSlash = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ROOT)

    private val requiredColumns = listOf(
        "date", "type", "category", "amount", "purpose", "description", "account"
    )

    /** Stable batch identifier so importing the same file twice is a no-op. */
    fun batchId(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return "csv-" + digest.take(8).joinToString("") { "%02x".format(it) }
    }

    fun parse(rawText: String): List<ImportedTransaction> {
        val rows = parseRows(rawText.removePrefix("\uFEFF"))
        if (rows.isEmpty()) throw CsvImportException("The CSV file is empty")

        val header = rows.first().map { it.trim().lowercase(Locale.ROOT) }
        val indexes = requiredColumns.associateWith { header.indexOf(it) }
        val missing = indexes.filterValues { it < 0 }.keys
        if (missing.isNotEmpty()) {
            throw CsvImportException(
                "Not a DayToDay import CSV (missing columns: ${missing.joinToString()})"
            )
        }

        val result = ArrayList<ImportedTransaction>(rows.size - 1)
        rows.drop(1).forEachIndexed { offset, cols ->
            val line = offset + 2
            if (cols.all { it.isBlank() }) return@forEachIndexed

            fun cell(name: String): String =
                cols.getOrNull(indexes.getValue(name))?.trim().orEmpty()

            val dateText = cell("date")
            val date = parseDate(dateText)
                ?: throw CsvImportException("Row $line: invalid date '$dateText'")

            val isIncome = when (cell("type").lowercase(Locale.ROOT)) {
                "income", "credit", "in", "cr" -> true
                "expense", "debit", "out", "dr", "" -> false
                else -> throw CsvImportException("Row $line: unknown type '${cell("type")}'")
            }

            val amountText = cell("amount").replace(",", "")
            val amountMinor = try {
                BigDecimal(amountText)
                    .setScale(2, RoundingMode.HALF_UP)
                    .movePointRight(2)
                    .longValueExact()
            } catch (_: Exception) {
                throw CsvImportException("Row $line: invalid amount '$amountText'")
            }
            if (amountMinor <= 0L) {
                throw CsvImportException("Row $line: amount must be greater than zero")
            }

            result += ImportedTransaction(
                date = date,
                isIncome = isIncome,
                category = cell("category").ifBlank { "Uncategorized" },
                amountMinor = amountMinor,
                purpose = cell("purpose"),
                description = cell("description"),
                account = cell("account").ifBlank { "Primary Account" }
            )
        }

        if (result.isEmpty()) throw CsvImportException("No transactions found in the CSV")
        return result
    }

    private fun parseDate(text: String): LocalDate? {
        if (text.isBlank()) return null
        return tryParse(text, isoDate)
            ?: tryParse(text, dayFirstDash)
            ?: tryParse(text, dayFirstSlash)
    }

    private fun tryParse(text: String, formatter: DateTimeFormatter): LocalDate? = try {
        LocalDate.parse(text, formatter)
    } catch (_: DateTimeParseException) {
        null
    }

    /** RFC-4180 style CSV reader: supports quoted commas, quotes and newlines. */
    private fun parseRows(text: String): List<List<String>> {
        val rows = ArrayList<List<String>>()
        var row = ArrayList<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < text.length) {
            val c = text[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i += 2
                    } else {
                        inQuotes = false
                        i++
                    }
                } else {
                    field.append(c)
                    i++
                }
            } else {
                when (c) {
                    '"' -> {
                        inQuotes = true
                        i++
                    }
                    ',' -> {
                        row.add(field.toString())
                        field.setLength(0)
                        i++
                    }
                    '\r' -> {
                        if (i + 1 < text.length && text[i + 1] == '\n') i++
                        row.add(field.toString())
                        field.setLength(0)
                        rows.add(row)
                        row = ArrayList()
                        i++
                    }
                    '\n' -> {
                        row.add(field.toString())
                        field.setLength(0)
                        rows.add(row)
                        row = ArrayList()
                        i++
                    }
                    else -> {
                        field.append(c)
                        i++
                    }
                }
            }
        }
        if (inQuotes) throw CsvImportException("The CSV file has an unterminated quoted field")
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString())
            rows.add(row)
        }
        return rows
    }
}

/**
 * Emoji and colour hints for categories that come from a Day to Day Expenses
 * export. Existing DayToDay categories keep their own colour/emoji.
 */
object ImportCategoryStyle {

    private val palette = intArrayOf(
        0xFFEF5350.toInt(), 0xFF42A5F5.toInt(), 0xFFFFA726.toInt(),
        0xFFAB47BC.toInt(), 0xFF26A69A.toInt(), 0xFF7E57C2.toInt(),
        0xFF8D6E63.toInt(), 0xFF78909C.toInt()
    )

    private val emojis = mapOf(
        "food and dining" to "\uD83C\uDF7D\uFE0F",
        "tea stall" to "\u2615",
        "cigarette" to "\uD83D\uDEAC",
        "riksha rent" to "\uD83D\uDEFA",
        "bus fare" to "\uD83D\uDE8C",
        "stationery" to "\u270F\uFE0F",
        "dining" to "\uD83C\uDF74",
        "mobile" to "\uD83D\uDCF1",
        "monthly total exp" to "\uD83E\uDDEE",
        "bills and utilities" to "\uD83E\uDDFE",
        "personal care" to "\uD83E\uDDF4",
        "medicines" to "\uD83D\uDC8A",
        "water" to "\uD83D\uDCA7",
        "gifts and donations" to "\uD83C\uDF81",
        "cc bill payment" to "\uD83D\uDCB3",
        "salary" to "\uD83D\uDCBC",
        "salon" to "\uD83D\uDC88",
        "bonus" to "\uD83C\uDF89",
        "reimbursement" to "\u21A9\uFE0F",
        "auto and transport" to "\uD83D\uDEFA",
        "electronics" to "\uD83D\uDD0C",
        "investment" to "\uD83D\uDCC8",
        "petrol/gas" to "\u26FD",
        "drinks" to "\uD83E\uDD64",
        "returned purchase" to "\uD83D\uDCE6",
        "official" to "\uD83C\uDFE2",
        "office" to "\uD83C\uDFE2",
        "groceries" to "\uD83D\uDED2",
        "gas" to "\uD83D\uDD25",
        "misc" to "\uD83E\uDDE9",
        "travel" to "\u2708\uFE0F",
        "savings" to "\uD83C\uDFE6",
        "fruits" to "\uD83C\uDF4E",
        "interest income" to "\uD83D\uDCB0",
        "vegetables" to "\uD83E\uDD6C",
        "clothing" to "\uD83D\uDC55",
        "health" to "\uD83C\uDFE5",
        "hotel" to "\uD83C\uDFE8",
        "printing and scanning" to "\uD83D\uDDA8\uFE0F",
        "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC66 family" to "\uD83C\uDFE0",
        "family" to "\uD83D\uDC6A",
        "laundry" to "\uD83E\uDDFA",
        "festivals" to "\uD83C\uDF8A",
        "education" to "\uD83D\uDCDA",
        "air tickets" to "\uD83C\uDFAB",
        "maid/driver" to "\uD83E\uDDF9",
        "uncategorized" to "\u2753"
    )

    fun emojiFor(name: String): String =
        emojis[name.trim().lowercase(Locale.ROOT)] ?: "\u2022"

    fun colorFor(name: String): Int {
        val index = (name.trim().lowercase(Locale.ROOT).hashCode() and 0x7FFFFFFF) % palette.size
        return palette[index]
    }
}
