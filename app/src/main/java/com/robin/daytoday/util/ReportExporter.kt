package com.robin.daytoday.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.robin.daytoday.data.Account
import com.robin.daytoday.data.Category
import com.robin.daytoday.data.Expense
import com.robin.daytoday.data.Transfer
import java.io.File
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ReportPeriod(
    val label: String,
    val incomeMinor: Long,
    val expenseMinor: Long,
    val count: Int
) {
    val netMinor: Long get() = incomeMinor - expenseMinor
}

data class ReportCategory(val name: String, val totalMinor: Long)

data class ReportAccount(val name: String, val balanceMinor: Long)

data class ReportData(
    val monthly: Boolean,
    val periods: List<ReportPeriod>,
    val categories: List<ReportCategory>,
    val accounts: List<ReportAccount>,
    val totalIncomeMinor: Long,
    val totalExpenseMinor: Long,
    val generatedAt: Long = System.currentTimeMillis()
) {
    val totalNetMinor: Long get() = totalIncomeMinor - totalExpenseMinor
    val totalCount: Int get() = periods.sumOf { it.count }
}

object ReportBuilder {

    fun build(
        monthly: Boolean,
        expenses: List<Expense>,
        categories: List<Category>,
        accounts: List<Account>,
        transfers: List<Transfer>,
        strings: AppStrings,
        today: YearMonth = YearMonth.now()
    ): ReportData {
        val byCategory = categories.associateBy { it.id }
        val periods: List<ReportPeriod>
        val rangeFrom: Long
        val rangeTo: Long
        if (monthly) {
            val months = (11 downTo 0).map { today.minusMonths(it.toLong()) }
            val grouped = expenses.groupBy { e ->
                val d = LocalDate.ofEpochDay(e.dateEpochDay)
                YearMonth.of(d.year, d.month)
            }
            periods = months.map { ym ->
                val list = grouped[ym].orEmpty()
                ReportPeriod(
                    label = strings.monthYear(ym),
                    incomeMinor = list.filter { it.isIncome }.sumOf { it.amountMinor },
                    expenseMinor = list.filter { !it.isIncome }.sumOf { it.amountMinor },
                    count = list.size
                )
            }
            rangeFrom = months.first().atDay(1).toEpochDay()
            rangeTo = months.last().atEndOfMonth().toEpochDay()
        } else {
            if (expenses.isEmpty()) {
                val year = today.year
                periods = listOf(ReportPeriod(strings.num(year), 0, 0, 0))
                rangeFrom = LocalDate.of(year, 1, 1).toEpochDay()
                rangeTo = LocalDate.of(year, 12, 31).toEpochDay()
            } else {
                val years = expenses.map { LocalDate.ofEpochDay(it.dateEpochDay).year }
                val firstYear = minOf(years.minOrNull() ?: today.year, today.year)
                val lastYear = maxOf(years.maxOrNull() ?: today.year, today.year)
                val grouped = expenses.groupBy { LocalDate.ofEpochDay(it.dateEpochDay).year }
                periods = (lastYear downTo firstYear).map { year ->
                    val list = grouped[year].orEmpty()
                    ReportPeriod(
                        label = strings.num(year),
                        incomeMinor = list.filter { it.isIncome }.sumOf { it.amountMinor },
                        expenseMinor = list.filter { !it.isIncome }.sumOf { it.amountMinor },
                        count = list.size
                    )
                }
                rangeFrom = LocalDate.of(firstYear, 1, 1).toEpochDay()
                rangeTo = LocalDate.of(lastYear, 12, 31).toEpochDay()
            }
        }

        val inRange = expenses.filter { it.dateEpochDay in rangeFrom..rangeTo }
        val categoryTotals = inRange
            .filter { !it.isIncome }
            .groupBy { it.categoryId }
            .map { (id, list) ->
                ReportCategory(
                    name = byCategory[id]?.name ?: strings.tr("Unknown"),
                    totalMinor = list.sumOf { it.amountMinor }
                )
            }
            .sortedByDescending { it.totalMinor }

        // Account balances cover the whole ledger (not only the reported range).
        val balance = accounts.associate { acc ->
            acc.name to acc.openingBalanceMinor
        }.toMutableMap()
        expenses.forEach { e ->
            val delta = if (e.isIncome) e.amountMinor else -e.amountMinor
            balance[e.account] = (balance[e.account] ?: 0L) + delta
        }
        transfers.forEach { t ->
            balance[t.fromAccount] = (balance[t.fromAccount] ?: 0L) - t.amountMinor
            balance[t.toAccount] = (balance[t.toAccount] ?: 0L) + t.amountMinor
        }
        val accountRows = accounts.map { ReportAccount(it.name, balance[it.name] ?: 0L) }

        return ReportData(
            monthly = monthly,
            periods = periods,
            categories = categoryTotals,
            accounts = accountRows,
            totalIncomeMinor = periods.sumOf { it.incomeMinor },
            totalExpenseMinor = periods.sumOf { it.expenseMinor }
        )
    }
}

object ReportExporter {

    private val stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT)

    fun exportPdf(context: Context, data: ReportData, strings: AppStrings): Intent {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "daytoday-report-${LocalDateTime.now().format(stamp)}.pdf")
        val symbol = context
            .getSharedPreferences("daytoday.settings", Context.MODE_PRIVATE)
            .getString("currency_symbol", "\u09F3") ?: "\u09F3"

        val document = PdfDocument()
        var pageNumber = 1
        var page = document.startPage(
            PdfDocument.PageInfo.Builder(595, 842, pageNumber).create()
        )
        var canvas: Canvas = page.canvas
        var y = 42f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(25, 28, 25)
            typeface = Typeface.DEFAULT
        }
        val muted = Color.rgb(95, 99, 104)
        val primary = Color.rgb(27, 94, 69)
        val lineColor = Color.rgb(210, 215, 210)

        fun newPage() {
            // Footer for the page being closed; the last page is stamped at the end.
            paint.color = muted
            paint.textSize = 9f
            paint.typeface = Typeface.DEFAULT
            canvas.drawText("Day to Day \u2022 ${strings.num(pageNumber)}", 36f, 822f, paint)
            document.finishPage(page)
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
            canvas = page.canvas
            y = 42f
        }

        fun ensure(height: Float) {
            if (y + height > 790f) newPage()
        }

        fun text(
            value: String,
            size: Float = 11f,
            bold: Boolean = false,
            color: Int = Color.rgb(25, 28, 25)
        ) {
            ensure(size + 6f)
            paint.color = color
            paint.textSize = size
            paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            canvas.drawText(value, 36f, y, paint)
            y += size + 7f
        }

        fun columns(cells: List<Pair<String, Float>>, bold: Boolean = false, size: Float = 10.5f, color: Int = Color.rgb(25, 28, 25)) {
            ensure(size + 6f)
            paint.color = color
            paint.textSize = size
            paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            cells.forEach { (value, x) -> canvas.drawText(value, x, y, paint) }
            y += size + 7f
        }

        fun rule() {
            ensure(10f)
            paint.color = lineColor
            paint.strokeWidth = 0.8f
            canvas.drawLine(36f, y, 559f, y, paint)
            y += 10f
        }

        text("Day to Day \u2014 " + strings.tr("Report"), 20f, bold = true, color = primary)
        text(
            (if (data.monthly) strings.tr("Monthly report") else strings.tr("Yearly report")) +
                "  \u2022  " + SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date(data.generatedAt)),
            10f,
            color = muted
        )
        y += 4f
        text(strings.tr("Summary"), 13f, bold = true, color = primary)
        columns(
            listOf(
                strings.tr("Income") + ": " + strings.money(data.totalIncomeMinor, symbol) to 36f,
                strings.tr("Expense") + ": " + strings.money(data.totalExpenseMinor, symbol) to 250f
            ),
            size = 11f
        )
        columns(
            listOf(
                strings.tr("Net balance") + ": " + strings.moneySigned(data.totalNetMinor, symbol) to 36f,
                strings.tr("Entries") + ": " + strings.num(data.totalCount) to 400f
            ),
            size = 11f
        )
        y += 4f
        rule()

        text(if (data.monthly) strings.tr("Month by month") else strings.tr("Year by year"), 13f, bold = true, color = primary)
        columns(
            listOf(
                strings.tr("Period") to 36f,
                strings.tr("Income") to 250f,
                strings.tr("Expense") to 365f,
                strings.tr("Net") to 480f
            ),
            bold = true,
            size = 10f,
            color = muted
        )
        data.periods.forEach { period ->
            columns(
                listOf(
                    period.label to 36f,
                    strings.money(period.incomeMinor, symbol) to 250f,
                    strings.money(period.expenseMinor, symbol) to 365f,
                    strings.moneySigned(period.netMinor, symbol) to 480f
                )
            )
        }
        y += 6f
        rule()

        if (data.categories.isNotEmpty()) {
            text(strings.tr("Expense by category"), 13f, bold = true, color = primary)
            data.categories.take(15).forEach { category ->
                columns(
                    listOf(
                        category.name to 36f,
                        strings.money(category.totalMinor, symbol) to 400f
                    )
                )
            }
            y += 6f
            rule()
        }

        if (data.accounts.isNotEmpty()) {
            text(strings.tr("Account balances"), 13f, bold = true, color = primary)
            data.accounts.forEach { account ->
                columns(
                    listOf(
                        account.name to 36f,
                        strings.money(account.balanceMinor, symbol) to 400f
                    )
                )
            }
        }

        paint.color = muted
        paint.textSize = 9f
        paint.typeface = Typeface.DEFAULT
        canvas.drawText(
            "Day to Day \u2022 ${strings.num(pageNumber)}",
            36f,
            822f,
            paint
        )
        document.finishPage(page)
        file.outputStream().use { document.writeTo(it) }
        document.close()

        return shareIntent(context, file, "application/pdf", strings.tr("Report"))
    }

    fun exportXlsx(context: Context, data: ReportData, strings: AppStrings): Intent {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "daytoday-report-${LocalDateTime.now().format(stamp)}.xlsx")
        val symbol = context
            .getSharedPreferences("daytoday.settings", Context.MODE_PRIVATE)
            .getString("currency_symbol", "\u09F3") ?: "\u09F3"

        data class Cell(val text: String?, val number: Double? = null, val bold: Boolean = false)

        val rows = mutableListOf<List<Cell>>()
        rows += listOf(Cell("Day to Day \u2014 " + strings.tr("Report"), bold = true))
        rows += listOf(
            Cell(
                (if (data.monthly) strings.tr("Monthly report") else strings.tr("Yearly report")) +
                    "  \u2022  " + SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(data.generatedAt))
            )
        )
        rows.add(emptyList())
        rows += listOf(Cell(strings.tr("Summary"), bold = true))
        rows += listOf(Cell(strings.tr("Income") + " ($symbol)"), Cell("", numberOf(data.totalIncomeMinor)))
        rows += listOf(Cell(strings.tr("Expense") + " ($symbol)"), Cell("", numberOf(data.totalExpenseMinor)))
        rows += listOf(Cell(strings.tr("Net balance") + " ($symbol)"), Cell("", numberOf(data.totalNetMinor)))
        rows += listOf(Cell(strings.tr("Entries")), Cell("", data.totalCount.toDouble()))
        rows.add(emptyList())
        rows += listOf(
            Cell(strings.tr("Period"), bold = true),
            Cell(strings.tr("Income") + " ($symbol)", bold = true),
            Cell(strings.tr("Expense") + " ($symbol)", bold = true),
            Cell(strings.tr("Net") + " ($symbol)", bold = true),
            Cell(strings.tr("Entries"), bold = true)
        )
        data.periods.forEach { p ->
            rows += listOf(
                Cell(p.label),
                Cell("", numberOf(p.incomeMinor)),
                Cell("", numberOf(p.expenseMinor)),
                Cell("", numberOf(p.netMinor)),
                Cell("", p.count.toDouble())
            )
        }
        if (data.categories.isNotEmpty()) {
            rows.add(emptyList())
            rows += listOf(
                Cell(strings.tr("Expense by category"), bold = true),
                Cell(strings.tr("Amount") + " ($symbol)", bold = true)
            )
            data.categories.forEach { c ->
                rows += listOf(Cell(c.name), Cell("", numberOf(c.totalMinor)))
            }
        }
        if (data.accounts.isNotEmpty()) {
            rows.add(emptyList())
            rows += listOf(
                Cell(strings.tr("Account balances"), bold = true),
                Cell(strings.tr("Balance") + " ($symbol)", bold = true)
            )
            data.accounts.forEach { a ->
                rows += listOf(Cell(a.name), Cell("", numberOf(a.balanceMinor)))
            }
        }

        ZipOutputStream(file.outputStream().buffered()).use { zip ->
            fun put(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            put(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""
            )
            put(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )
            put(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
<sheets><sheet name="Report" sheetId="1" r:id="rId1"/></sheets>
</workbook>"""
            )
            put(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
            )
            put(
                "xl/styles.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts>
<fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills>
<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
<cellXfs count="2"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/></cellXfs>
<cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>
</styleSheet>"""
            )

            val sheet = StringBuilder()
            sheet.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            sheet.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
            sheet.append("""<cols><col min="1" max="1" width="34" customWidth="1"/><col min="2" max="5" width="16" customWidth="1"/></cols>""")
            sheet.append("<sheetData>")
            rows.forEachIndexed { rIndex, row ->
                val rowNum = rIndex + 1
                sheet.append("""<row r="$rowNum">""")
                row.forEachIndexed { cIndex, cell ->
                    val ref = columnName(cIndex) + rowNum
                    val style = if (cell.bold) """ s="1"""" else ""
                    if (cell.number != null) {
                        sheet.append("""<c r="$ref"$style><v>${cell.number}</v></c>""")
                    } else {
                        val text = escapeXml(cell.text ?: "")
                        sheet.append("""<c r="$ref" t="inlineStr"$style><is><t xml:space="preserve">$text</t></is></c>""")
                    }
                }
                sheet.append("</row>")
            }
            sheet.append("</sheetData></worksheet>")
            put("xl/worksheets/sheet1.xml", sheet.toString())
        }

        return shareIntent(
            context,
            file,
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            strings.tr("Report")
        )
    }

    private fun numberOf(minor: Long): Double = minor / 100.0

    private fun columnName(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (true) {
            sb.insert(0, ('A' + (n % 26)))
            n = n / 26 - 1
            if (n < 0) break
        }
        return sb.toString()
    }

    private fun escapeXml(text: String): String = buildString(text.length) {
        text.forEach { ch ->
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }

    private fun shareIntent(context: Context, file: File, mime: String, title: String): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Day to Day $title")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
            title
        )
    }
}
