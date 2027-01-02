package com.robin.daytoday.data

import com.robin.daytoday.util.DayToDayCsvImport
import com.robin.daytoday.util.ImportCategoryStyle
import com.robin.daytoday.util.SmsTransactionParser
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

data class CategoryDeleteResult(val movedEntries: Int, val targetName: String)

class ExpenseRepository(
    private val expenseDao: ExpenseDao,
    private val categoryDao: CategoryDao,
    private val recurringDao: RecurringDao,
    private val accountDao: AccountDao,
    private val transferDao: TransferDao,
    private val budgetDao: BudgetDao,
    private val goalDao: GoalDao,
    private val debtDao: DebtDao
) {

    // ---------------------------------------------------------------- expenses

    fun observeAllExpenses(): Flow<List<Expense>> = expenseDao.observeAll()

    fun observeExpensesBetween(fromDay: Long, toDay: Long): Flow<List<Expense>> =
        expenseDao.observeBetween(fromDay, toDay)

    fun search(
        fromDay: Long,
        toDay: Long,
        categoryId: Long,
        type: Int = -1,
        minMinor: Long = -1L,
        maxMinor: Long = -1L,
        account: String = "",
        query: String = ""
    ): Flow<List<Expense>> = expenseDao.search(
        fromDay = fromDay,
        toDay = toDay,
        categoryId = categoryId,
        type = type,
        minMinor = minMinor,
        maxMinor = maxMinor,
        account = account.trim(),
        query = query.trim()
    )

    fun observeAccounts(): Flow<List<String>> = expenseDao.observeAccounts()

    suspend fun expenseById(id: Long): Expense? = expenseDao.findById(id)

    suspend fun allExpensesOnce(): List<Expense> = expenseDao.getAllOnce()

    /** File names of receipt photos referenced by active and trashed entries. */
    suspend fun receiptPathsOnce(): Set<String> = expenseDao.getAllReceiptPaths().toSet()

    suspend fun save(expense: Expense): Long =
        if (expense.id == 0L) expenseDao.insert(expense) else {
            expenseDao.update(expense)
            expense.id
        }

    /** Moves an entry to Trash. It can be restored for [TRASH_RETENTION_DAYS] days. */
    suspend fun delete(expense: Expense, now: Long = System.currentTimeMillis()): Boolean =
        expenseDao.softDelete(expense.id, now) > 0

    /** Moves every live entry to Trash and returns how many were moved. */
    suspend fun deleteAllExpenses(now: Long = System.currentTimeMillis()): Int =
        expenseDao.softDeleteAll(now)

    // -------------------------------------------------------------- trash / undo

    fun observeTrash(): Flow<List<Expense>> = expenseDao.observeTrash()

    fun observeTrashCount(): Flow<Int> = expenseDao.observeTrashCount()

    suspend fun restoreFromTrash(id: Long) = expenseDao.restoreFromTrash(id)

    suspend fun deleteForever(id: Long) = expenseDao.deleteForever(id)

    suspend fun emptyTrash() = expenseDao.emptyTrash()

    /** Permanently removes entries that have been sitting in Trash for over 7 days. */
    suspend fun purgeExpiredTrash(now: Long = System.currentTimeMillis()): Int =
        expenseDao.purgeTrashBefore(now - TRASH_RETENTION_DAYS * DAY_MILLIS)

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

        // Accounts named in the file get an account row so balances can track them.
        rows.map { it.account.trim() }.filter { it.isNotEmpty() }.distinct().forEach { name ->
            ensureAccount(name, Account.TYPE_OTHER)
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
                account = row.account.ifBlank { Account.DEFAULT_NAME },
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

    /**
     * Parses a bank / mobile-banking transaction SMS and inserts a ledger entry.
     * Returns false when the SMS is not a completed transaction or was already
     * imported (deduplicated through [Expense.importBatch]).
     */
    suspend fun addSmsTransaction(
        sender: String,
        body: String,
        today: LocalDate = LocalDate.now()
    ): Boolean {
        val parsed = SmsTransactionParser.parse(body, sender) ?: return false
        val batch = SmsTransactionParser.batchId(sender, body)
        if (expenseDao.countByImportBatch(batch) > 0) return false
        val categories = categoryDao.getAllOnce()
        if (categories.isEmpty()) return false
        val category = parsed.categoryHint?.let { hint ->
            categories.firstOrNull { it.name.equals(hint, ignoreCase = true) }
        } ?: categories.firstOrNull { it.name.equals("Other", ignoreCase = true) }
            ?: categories.first()

        val accounts = accountDao.getAllOnce()
        val account = accounts.firstOrNull { it.name == Account.DEFAULT_NAME }?.name
            ?: accounts.firstOrNull()?.name
            ?: Account.DEFAULT_NAME.also { ensureAccount(it, Account.TYPE_CASH) }

        expenseDao.insert(
            Expense(
                amountMinor = parsed.amountMinor,
                categoryId = category.id,
                note = "SMS",
                dateEpochDay = today.toEpochDay(),
                isIncome = parsed.isIncome,
                description = parsed.description,
                account = account,
                importBatch = batch
            )
        )
        return true
    }

    // -------------------------------------------------------------- categories

    fun observeCategories(): Flow<List<Category>> = categoryDao.observeAll()

    suspend fun categoriesOnce(): List<Category> = categoryDao.getAllOnce()

    suspend fun addCategory(category: Category): Long = categoryDao.insert(category)

    suspend fun updateCategory(category: Category) = categoryDao.update(category)

    /**
     * Deletes a custom category after moving all of its entries (and recurring
     * templates) to "Other" or, if that is missing, to the first remaining
     * category. Returns null when nothing could be deleted.
     */
    suspend fun deleteCategory(category: Category): CategoryDeleteResult? {
        if (category.isDefault) return null
        val all = categoryDao.getAllOnce()
        val target = all.firstOrNull {
            it.id != category.id && it.name.equals("Other", ignoreCase = true)
        } ?: all.firstOrNull { it.id != category.id } ?: return null

        val moved = expenseDao.countActiveByCategory(category.id)
        expenseDao.reassignCategory(category.id, target.id)
        recurringDao.reassignCategory(category.id, target.id)
        budgetDao.delete(category.id)
        categoryDao.delete(category)
        return CategoryDeleteResult(movedEntries = moved, targetName = target.name)
    }

    /**
     * Merges [source] into [target]: every entry and recurring template that used
     * [source] now belongs to [target], and [source] is deleted. Returns the number
     * of live entries that moved.
     */
    suspend fun mergeCategory(source: Category, target: Category): Int {
        require(source.id != target.id) { "Cannot merge a category into itself" }
        val moved = expenseDao.countActiveByCategory(source.id)
        expenseDao.reassignCategory(source.id, target.id)
        recurringDao.reassignCategory(source.id, target.id)
        budgetDao.delete(source.id)
        categoryDao.delete(source)
        return moved
    }

    suspend fun seedDefaultsIfEmpty() {
        if (categoryDao.count() == 0) {
            DefaultCategories.all.forEach { categoryDao.insert(it) }
        }
    }

    // ---------------------------------------------------------------- accounts

    fun observeAccountList(): Flow<List<Account>> = accountDao.observeAll()

    fun observeTransfers(): Flow<List<Transfer>> = transferDao.observeAll()

    fun observeCategoryBudgets(): Flow<List<CategoryBudget>> = budgetDao.observeAll()

    suspend fun accountsOnce(): List<Account> = accountDao.getAllOnce()

    suspend fun transfersOnce(): List<Transfer> = transferDao.getAllOnce()

    suspend fun categoryBudgetsOnce(): List<CategoryBudget> {
        // No dedicated getAll query needed: collect the flow's current value via DAO list.
        return budgetDao.getAllOnce()
    }

    private suspend fun ensureAccount(name: String, type: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        if (accountDao.findByName(trimmed) != null) return
        val palette = intArrayOf(
            0xFF1B5E45.toInt(), 0xFF42A5F5.toInt(), 0xFFAB47BC.toInt(),
            0xFFEF6C00.toInt(), 0xFF00897B.toInt(), 0xFFC62828.toInt()
        )
        val color = palette[(accountDao.count()) % palette.size]
        accountDao.insert(
            Account(
                name = trimmed,
                type = type,
                colorArgb = color
            )
        )
    }

    /** Makes sure "Primary Account" exists and every account name used in entries has a row. */
    suspend fun seedAccountsIfEmpty() {
        if (accountDao.count() == 0) {
            accountDao.insert(
                Account(name = Account.DEFAULT_NAME, type = Account.TYPE_CASH)
            )
        }
        expenseDao.distinctAccountsOnce().forEach { ensureAccount(it, Account.TYPE_OTHER) }
        recurringDao.getAllOnce().map { it.account }.distinct().forEach {
            ensureAccount(it, Account.TYPE_OTHER)
        }
    }

    suspend fun saveAccount(account: Account): Long {
        val trimmed = account.name.trim()
        require(trimmed.isNotEmpty()) { "Account name is required" }
        if (account.id == 0L) {
            require(accountDao.findByName(trimmed) == null) { "Duplicate account" }
            return accountDao.insert(account.copy(name = trimmed))
        }
        val existing = accountDao.getAllOnce().firstOrNull { it.id == account.id }
            ?: error("Account not found")
        val clash = accountDao.findByName(trimmed)
        if (clash != null && clash.id != account.id) error("Duplicate account")
        if (existing.name != trimmed) {
            // Keep the ledger linked by name: rename everywhere atomically enough.
            expenseDao.renameAccount(existing.name, trimmed)
            transferDao.renameFrom(existing.name, trimmed)
            transferDao.renameTo(existing.name, trimmed)
            recurringDao.renameAccount(existing.name, trimmed)
        }
        accountDao.update(account.copy(name = trimmed))
        return account.id
    }

    /**
     * Deletes an account only when it is neither the primary account nor used by
     * any entry or transfer. Returns true when it was removed.
     */
    suspend fun deleteAccount(account: Account): Boolean {
        if (account.name == Account.DEFAULT_NAME) return false
        // Always keep at least one account so entries can never be orphaned.
        if (accountDao.count() <= 1) return false
        if (expenseDao.countByAccount(account.name) > 0) return false
        if (transferDao.countForAccount(account.name) > 0) return false
        // Recurring templates would recreate entries pointing at a deleted account.
        if (recurringDao.getAllOnce().any { it.account == account.name }) return false
        accountDao.delete(account)
        return true
    }

    suspend fun addTransfer(transfer: Transfer): Long = transferDao.insert(transfer)

    suspend fun deleteTransfer(transfer: Transfer) = transferDao.delete(transfer)

    // ------------------------------------------------------------------ budgets

    suspend fun setCategoryBudget(categoryId: Long, amountMinor: Long) {
        if (amountMinor <= 0L) budgetDao.delete(categoryId)
        else budgetDao.upsert(CategoryBudget(categoryId, amountMinor))
    }

    // --------------------------------------------------------------- recurring

    fun observeRecurring(): Flow<List<RecurringExpense>> = recurringDao.observeAll()

    suspend fun recurringOnce(): List<RecurringExpense> = recurringDao.enabledOnce()

    suspend fun allRecurringOnce(): List<RecurringExpense> = recurringDao.getAllOnce()

    suspend fun recurringById(id: Long): RecurringExpense? = recurringDao.findById(id)

    suspend fun saveRecurring(item: RecurringExpense): Long =
        if (item.id == 0L) recurringDao.insert(item) else {
            recurringDao.update(item)
            item.id
        }

    suspend fun deleteRecurring(item: RecurringExpense) = recurringDao.delete(item)

    /**
     * Adds one entry per enabled template for the most recent due date that has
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
                        note = template.note.ifBlank {
                            if (template.isIncome) "Recurring income" else "Recurring"
                        },
                        dateEpochDay = dueEpochDay,
                        isIncome = template.isIncome,
                        account = template.account.ifBlank { Account.DEFAULT_NAME }
                    )
                )
                recurringDao.update(template.copy(lastAddedEpochDay = dueEpochDay))
            }
        }
    }

    // ---------------------------------------------------------- savings goals

    fun observeGoals(): Flow<List<SavingsGoal>> = goalDao.observeGoals()

    fun observeGoalContributions(): Flow<List<GoalContribution>> =
        goalDao.observeContributions()

    suspend fun goalById(id: Long): SavingsGoal? = goalDao.findById(id)

    suspend fun saveGoal(goal: SavingsGoal): Long {
        val trimmed = goal.name.trim()
        require(trimmed.isNotEmpty()) { "Goal name is required" }
        require(goal.targetMinor > 0L) { "Target must be greater than zero" }
        return if (goal.id == 0L) {
            goalDao.insertGoal(goal.copy(name = trimmed))
        } else {
            goalDao.updateGoal(goal.copy(name = trimmed))
            goal.id
        }
    }

    /** Deletes a goal together with its contribution history. */
    suspend fun deleteGoal(goal: SavingsGoal) {
        goalDao.deleteContributions(goal.id)
        goalDao.deleteGoal(goal)
    }

    /**
     * Adds money to (positive amount) or withdraws from (negative amount) a goal.
     * Returns false when a withdrawal would take the saved amount below zero.
     */
    suspend fun addGoalContribution(
        goalId: Long,
        amountMinor: Long,
        note: String = "",
        date: LocalDate = LocalDate.now()
    ): Boolean {
        if (amountMinor == 0L) return false
        if (amountMinor < 0L && goalDao.savedFor(goalId) + amountMinor < 0L) return false
        goalDao.insertContribution(
            GoalContribution(
                goalId = goalId,
                amountMinor = amountMinor,
                note = note.trim(),
                dateEpochDay = date.toEpochDay()
            )
        )
        return true
    }

    // ----------------------------------------------------------- debts / loans

    fun observeDebts(): Flow<List<Debt>> = debtDao.observeDebts()

    fun observeDebtPayments(): Flow<List<DebtPayment>> = debtDao.observePayments()

    suspend fun debtById(id: Long): Debt? = debtDao.findById(id)

    suspend fun saveDebt(debt: Debt): Long {
        val trimmed = debt.person.trim()
        require(trimmed.isNotEmpty()) { "Name is required" }
        require(debt.amountMinor > 0L) { "Amount must be greater than zero" }
        require(debt.type == Debt.TYPE_LENT || debt.type == Debt.TYPE_BORROWED) {
            "Unknown debt type"
        }
        return if (debt.id == 0L) {
            debtDao.insertDebt(debt.copy(person = trimmed))
        } else {
            debtDao.updateDebt(debt.copy(person = trimmed))
            debt.id
        }
    }

    /** Deletes a debt and all of its payment records. */
    suspend fun deleteDebt(debt: Debt) {
        debtDao.deletePayments(debt.id)
        debtDao.deleteDebt(debt)
    }

    /**
     * Records a (partial or full) repayment. Returns false when the debt no
     * longer exists or the payment is not positive / exceeds what is still owed.
     */
    suspend fun addDebtPayment(
        debtId: Long,
        amountMinor: Long,
        note: String = "",
        date: LocalDate = LocalDate.now()
    ): Boolean {
        if (amountMinor <= 0L) return false
        val debt = debtDao.findById(debtId) ?: return false
        val remaining = debt.amountMinor - debtDao.paidFor(debtId)
        if (amountMinor > remaining) return false
        debtDao.insertPayment(
            DebtPayment(
                debtId = debtId,
                amountMinor = amountMinor,
                note = note.trim(),
                dateEpochDay = date.toEpochDay()
            )
        )
        return true
    }

    companion object {
        const val TRASH_RETENTION_DAYS = 7L
        private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
    }
}
