package com.robin.daytoday.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.robin.daytoday.AppSettings
import com.robin.daytoday.data.Category
import com.robin.daytoday.data.Expense
import com.robin.daytoday.data.ExpenseRepository
import com.robin.daytoday.ui.budgets.CategoryBudgetRow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class CategoryTotal(val category: Category, val totalMinor: Long)

data class HomeUiState(
    val month: YearMonth = YearMonth.now(),
    val totalMinor: Long = 0L,
    val incomeMinor: Long = 0L,
    val todayTotalMinor: Long = 0L,
    val budgetMinor: Long = 0L,
    val count: Int = 0,
    val expenses: List<Expense> = emptyList(),
    val categories: Map<Long, Category> = emptyMap(),
    val byCategory: List<CategoryTotal> = emptyList(),
    val categoryBudgets: List<CategoryBudgetRow> = emptyList(),
    val savedMinor: Long = 0L,
    val goalCount: Int = 0,
    val completedGoalCount: Int = 0,
    val receivableMinor: Long = 0L,
    val payableMinor: Long = 0L,
    val accountsBalanceMinor: Long = 0L,
    val loading: Boolean = true
) {
    val netMinor: Long get() = incomeMinor - totalMinor
    val budgetRemainingMinor: Long get() = budgetMinor - totalMinor
    val overBudget: Boolean get() = budgetMinor > 0L && totalMinor > budgetMinor
    val overBudgetCategories: List<CategoryBudgetRow> get() = categoryBudgets.filter { it.over }
    val categoryBudgetSpentMinor: Long get() = categoryBudgets.sumOf { it.spentMinor }
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val repo: ExpenseRepository,
    private val settings: AppSettings
) : ViewModel() {

    private data class MonthData(
        val month: YearMonth,
        val incomeMinor: Long,
        val totalMinor: Long,
        val todayTotalMinor: Long,
        val count: Int,
        val expenses: List<Expense>,
        val categories: Map<Long, Category>,
        val byCategory: List<CategoryTotal>,
        val categoryBudgets: List<CategoryBudgetRow>,
        val budgetMinor: Long
    )

    private data class PlanningData(
        val savedMinor: Long,
        val goalCount: Int,
        val completedGoalCount: Int,
        val receivableMinor: Long,
        val payableMinor: Long
    )

    private val month = MutableStateFlow(YearMonth.now())

    private val monthData = month.flatMapLatest { current ->
        val from = current.atDay(1).toEpochDay()
        val to = current.atEndOfMonth().toEpochDay()
        combine(
            repo.observeExpensesBetween(from, to),
            repo.observeCategories(),
            repo.observeCategoryBudgets(),
            settings.monthlyBudget
        ) { expenses, categories, categoryBudgets, budget ->
            val byId = categories.associateBy { it.id }
            val today = LocalDate.now().toEpochDay()
            val spending = expenses.filter { !it.isIncome }
            val spentByCategory = spending
                .groupBy { it.categoryId }
                .mapValues { entry -> entry.value.sumOf { it.amountMinor } }
            val budgetRows = categoryBudgets.mapNotNull { item ->
                byId[item.categoryId]?.let { category ->
                    CategoryBudgetRow(
                        category = category,
                        budgetMinor = item.amountMinor,
                        spentMinor = spentByCategory[category.id] ?: 0L
                    )
                }
            }.sortedWith(
                compareByDescending<CategoryBudgetRow> { it.over }
                    .thenByDescending { it.spentMinor.toFloat() / it.budgetMinor.coerceAtLeast(1L) }
            )
            val totalSpent = spending.sumOf { it.amountMinor }
            MonthData(
                month = current,
                incomeMinor = expenses.filter { it.isIncome }.sumOf { it.amountMinor },
                totalMinor = totalSpent,
                todayTotalMinor = spending
                    .filter { it.dateEpochDay == today }
                    .sumOf { it.amountMinor },
                count = expenses.size,
                expenses = expenses,
                categories = byId,
                byCategory = spending
                    .groupBy { it.categoryId }
                    .mapNotNull { (id, list) ->
                        byId[id]?.let { category ->
                            CategoryTotal(category, list.sumOf { it.amountMinor })
                        }
                    }
                    .sortedByDescending { it.totalMinor },
                categoryBudgets = budgetRows,
                budgetMinor = budget
            )
        }
    }

    private val planningData = combine(
        repo.observeGoals(),
        repo.observeGoalContributions(),
        repo.observeDebts(),
        repo.observeDebtPayments()
    ) { goals, contributions, debts, payments ->
        val savedByGoal = contributions.groupBy { it.goalId }
            .mapValues { entry -> entry.value.sumOf { it.amountMinor } }
        val completed = goals.count { goal ->
            (savedByGoal[goal.id] ?: 0L) >= goal.targetMinor
        }
        val paidByDebt = payments.groupBy { it.debtId }
            .mapValues { entry -> entry.value.sumOf { it.amountMinor } }
        var receivable = 0L
        var payable = 0L
        debts.forEach { debt ->
            val outstanding = (debt.amountMinor - (paidByDebt[debt.id] ?: 0L))
                .coerceAtLeast(0L)
            if (outstanding > 0L) {
                if (debt.isLent) receivable += outstanding else payable += outstanding
            }
        }
        PlanningData(
            savedMinor = contributions.sumOf { it.amountMinor },
            goalCount = goals.size,
            completedGoalCount = completed,
            receivableMinor = receivable,
            payableMinor = payable
        )
    }

    private val accountsBalance = combine(
        repo.observeAccountList(),
        repo.observeAllExpenses(),
        repo.observeTransfers()
    ) { accounts, allExpenses, transfers ->
        val balances = accounts.associate { it.name to it.openingBalanceMinor }.toMutableMap()
        allExpenses.forEach { e ->
            val delta = if (e.isIncome) e.amountMinor else -e.amountMinor
            balances[e.account] = (balances[e.account] ?: 0L) + delta
        }
        transfers.forEach { t ->
            balances[t.fromAccount] = (balances[t.fromAccount] ?: 0L) - t.amountMinor
            balances[t.toAccount] = (balances[t.toAccount] ?: 0L) + t.amountMinor
        }
        accounts.sumOf { balances[it.name] ?: it.openingBalanceMinor }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        monthData,
        planningData,
        accountsBalance
    ) { m, p, totalAccounts ->
        HomeUiState(
            month = m.month,
            totalMinor = m.totalMinor,
            incomeMinor = m.incomeMinor,
            todayTotalMinor = m.todayTotalMinor,
            budgetMinor = m.budgetMinor,
            count = m.count,
            expenses = m.expenses,
            categories = m.categories,
            byCategory = m.byCategory,
            categoryBudgets = m.categoryBudgets,
            savedMinor = p.savedMinor,
            goalCount = p.goalCount,
            completedGoalCount = p.completedGoalCount,
            receivableMinor = p.receivableMinor,
            payableMinor = p.payableMinor,
            accountsBalanceMinor = totalAccounts,
            loading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun previousMonth() {
        month.value = month.value.minusMonths(1)
    }

    fun nextMonth() {
        month.value = month.value.plusMonths(1)
    }

    fun delete(expense: Expense) {
        viewModelScope.launch { repo.delete(expense) }
    }

    companion object {
        fun factory(repo: ExpenseRepository, settings: AppSettings) = viewModelFactory {
            initializer { HomeViewModel(repo, settings) }
        }
    }
}
