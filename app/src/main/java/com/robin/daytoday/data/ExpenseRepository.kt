package com.robin.daytoday.data

import com.robin.daytoday.util.DayToDayCsvImport
import com.robin.daytoday.util.ImportCategoryStyle
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.Locale
import kotlin.math.min

data class ImportResult(
    val imported: Int,
    val alreadyImported: Boolean,
    val categoriesAdded: Int,
    val batch: String
)

class ExpenseRepository(
    private val expenseDao: ExpenseDao,
    private val categoryDao: CategoryDao,
    private val recurringDao: RecurringDao
) {

    // ---------------------------------------------------------------- expenses

    fun observeAllExpenses(): Flow<List<Expense>> = expenseDao.observeAll()

    fun observeExpensesBetween(fromDay: Long, toDay: Long): Flow<List<Expense>> =
        expenseDao.observeBetween(fromDay, toDay)

    fun search(
        fromDay: Long,
        toDay: Long,
        categoryId: Long,
        query: String
    ): Flow<List<Expense>> = expenseDao.search(fromDay, toDay, categoryId, query.trim())

    suspend fun expenseById(id: Long): Expense? = expenseDao.findById(id)

    suspend fun allExpensesOnce(): List<Expense> = expenseDao.getAllOnce()

    suspend fun save(expense: Expense): Long =
        if (expense.id == 0L) expenseDao.insert(expense) else {
            expenseDao.update(expense)
            expense.id
        }

    suspend fun delete(expense: Expense) = expenseDao.delete(expense)

    suspend fun deleteAllExpenses() = expenseDao.deleteAll()

    /**
     * Imports a CSV created by `tools/convert_day_to_day_xls.py` (or DayToDay's
     * own export). Categories are created on demand; re-importing the exact same
     * file is skipped using a hash of the CSV text stored on every inserted row.
     */
    suspend fun importDayToDayCsv(csvText: String): ImportResult {
        val rows = DayToDayCsvImport.parse(csvText)
        val batch = DayToDayCsvImport.batchId(csvText)
        if (expenseDao.countByImportBatch(batch) > 0) {
            return ImportResult(0, alreadyImported = true, categoriesAdded = 0, batch = batch)
        }

        val existing = categoryDao.getAllOnce()
            .associateBy { it.name.trim().lowercase(Locale.ROOT) }
            .toMutableMap()
        val categoryIds = HashMap<String, Long>()
        var categoriesAdded = 0

        rows.map { it.category }.distinctBy { it.trim().lowercase(Locale.ROOT) }.forEach { name ->
            val trimmed = name.trim()
            val key = trimmed.lowercase(Locale.ROOT)
            val known = existing[key]
            if (known != null) {
                categoryIds[key] = known.id
            } else {
                val category = Category(
                    name = trimmed,
                    colorArgb = ImportCategoryStyle.colorFor(trimmed),
                    emoji = ImportCategoryStyle.emojiFor(trimmed),
                    isDefault = false
                )
                val id = categoryDao.insert(category)
                existing[key] = category.copy(id = id)
                categoryIds[key] = id
                categoriesAdded++
            }
        }

        // Earlier rows in the file become slightly newer timestamps so the home
        // list keeps the original (newest first) order for entries on the same day.
        val baseTime = System.currentTimeMillis()
        val imported = rows.mapIndexed { index, row ->
            Expense(
                amountMinor = row.amountMinor,
                categoryId = categoryIds.getValue(row.category.trim().lowercase(Locale.ROOT)),
                note = row.purpose,
                dateEpochDay = row.date.toEpochDay(),
                createdAt = baseTime - index,
                isIncome = row.isIncome,
                description = row.description,
                account = row.account,
                importBatch = batch
            )
        }
        expenseDao.insertAll(imported)
        return ImportResult(
            imported = imported.size,
            alreadyImported = false,
            categoriesAdded = categoriesAdded,
            batch = batch
        )
    }

    // -------------------------------------------------------------- categories

    fun observeCategories(): Flow<List<Category>> = categoryDao.observeAll()

    suspend fun categoriesOnce(): List<Category> = categoryDao.getAllOnce()

    suspend fun addCategory(category: Category): Long = categoryDao.insert(category)

    suspend fun deleteCategory(category: Category) {
        categoryDao.delete(category)
    }

    suspend fun seedDefaultsIfEmpty() {
        if (categoryDao.count() == 0) {
            DefaultCategories.all.forEach { categoryDao.insert(it) }
        }
    }

    // --------------------------------------------------------------- recurring

    fun observeRecurring(): Flow<List<RecurringExpense>> = recurringDao.observeAll()

    suspend fun recurringOnce(): List<RecurringExpense> = recurringDao.enabledOnce()

    suspend fun saveRecurring(item: RecurringExpense): Long =
        if (item.id == 0L) recurringDao.insert(item) else {
            recurringDao.update(item)
            item.id
        }

    suspend fun deleteRecurring(item: RecurringExpense) = recurringDao.delete(item)

    /**
     * Adds one expense per enabled template for the most recent due date that has
     * not been materialised yet. Safe to call on every app start; it is idempotent
     * because [RecurringExpense.lastAddedEpochDay] advances after each insert.
     */
    suspend fun materializeRecurring(today: LocalDate = LocalDate.now()) {
        val templates = recurringDao.enabledOnce()
        templates.forEach { template ->
            val current = today.withDayOfMonth(
                min(template.dayOfMonth, today.lengthOfMonth())
            )
            val due = if (current.isAfter(today)) {
                val previous = today.minusMonths(1)
                previous.withDayOfMonth(
                    min(template.dayOfMonth, previous.lengthOfMonth())
                )
            } else {
                current
            }
            val dueEpochDay = due.toEpochDay()
            if (template.lastAddedEpochDay < dueEpochDay) {
                expenseDao.insert(
                    Expense(
                        amountMinor = template.amountMinor,
                        categoryId = template.categoryId,
                        note = template.note.ifBlank { "Recurring" },
                        dateEpochDay = dueEpochDay
                    )
                )
                recurringDao.update(template.copy(lastAddedEpochDay = dueEpochDay))
            }
        }
    }
}
