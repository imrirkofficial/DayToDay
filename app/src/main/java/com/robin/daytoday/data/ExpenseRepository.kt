package com.robin.daytoday.data

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import kotlin.math.min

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
