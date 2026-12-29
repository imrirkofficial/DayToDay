package com.robin.daytoday.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.robin.daytoday.data.Category
import com.robin.daytoday.data.Expense
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object CsvExport {

    private val fileStamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")

    /**
     * Writes every expense to a UTF-8 CSV file inside the cache directory and
     * returns a share intent for it. No storage permission is required.
     */
    fun buildShareIntent(
        context: Context,
        expenses: List<Expense>,
        categories: List<Category>
    ): Intent {
        val byId = categories.associateBy { it.id }
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "daytoday-${LocalDate.now().format(fileStamp)}.csv")

        file.bufferedWriter(Charsets.UTF_8).use { out ->
            out.write("\uFEFF") // BOM so Excel opens UTF-8 correctly
            out.write("Date,Category,Amount,Note\n")
            expenses.sortedBy { it.dateEpochDay }.forEach { expense ->
                val date = LocalDate.ofEpochDay(expense.dateEpochDay).toString()
                val category = byId[expense.categoryId]?.name ?: "Unknown"
                val amount = Money.formatPlain(expense.amountMinor)
                val note = expense.note.replace("\"", "\"\"").replace("\n", " ")
                out.write("$date,\"$category\",$amount,\"$note\"\n")
            }
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        return Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Day to Day export")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
            "Export expenses"
        )
    }
}
