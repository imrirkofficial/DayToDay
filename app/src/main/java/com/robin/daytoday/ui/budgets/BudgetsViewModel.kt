package com.robin.daytoday.ui.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.robin.daytoday.AppSettings
import com.robin.daytoday.data.Category
import com.robin.daytoday.data.ExpenseRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth

data class CategoryBudgetRow(
    val category: Category,
    val budgetMinor: Long,
    val spentMinor: Long
) {
    val over: Boolean get() = budgetMinor > 0L && spentMinor > budgetMinor
}

data class BudgetsUiState(
    val month: YearMonth = YearMonth.now(),
    val monthlyMinor: Long = 0L,
    val rows: List<CategoryBudgetRow> = emptyList(),
    val totalSpentMinor: Long = 0L,
    val totalCategoryBudgetMinor: Long = 0L,
    val loading: Boolean = true
) {
    val overBudgetCategories: List<CategoryBudgetRow> get() = rows.filter { it.over }
}

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetsViewModel(
    private val repo: ExpenseRepository,
    private val settings: AppSettings
) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())

    val uiState: StateFlow<BudgetsUiState> = month
        .flatMapLatest { current ->
            val from = current.atDay(1).toEpochDay()
            val to = current.atEndOfMonth().toEpochDay()
            combine(
                repo.observeCategories(),
                repo.observeCategoryBudgets(),
                repo.observeExpensesBetween(from, to),
                settings.monthlyBudget
            ) { categories, budgets, expenses, monthly ->
                val spentByCategory = expenses
                    .filter { !it.isIncome }
                    .groupBy { it.categoryId }
                    .mapValues { entry -> entry.value.sumOf { it.amountMinor } }
                val budgetById = budgets.associate { it.categoryId to it.amountMinor }
                val rows = categories
                    .map { category ->
                        CategoryBudgetRow(
                            category = category,
                            budgetMinor = budgetById[category.id] ?: 0L,
                            spentMinor = spentByCategory[category.id] ?: 0L
                        )
                    }
                    .sortedWith(
                        compareByDescending<CategoryBudgetRow> { it.budgetMinor > 0L }
                            .thenByDescending { it.spentMinor }
                    )
                BudgetsUiState(
                    month = current,
                    monthlyMinor = monthly,
                    rows = rows,
                    totalSpentMinor = expenses.filter { !it.isIncome }.sumOf { it.amountMinor },
                    totalCategoryBudgetMinor = budgets.sumOf { it.amountMinor },
                    loading = false
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BudgetsUiState())

    fun setGlobalBudget(minor: Long) = settings.setMonthlyBudget(minor)

    fun setCategoryBudget(categoryId: Long, minor: Long) {
        viewModelScope.launch { repo.setCategoryBudget(categoryId, minor) }
    }

    companion object {
        fun factory(repo: ExpenseRepository, settings: AppSettings) = viewModelFactory {
            initializer { BudgetsViewModel(repo, settings) }
        }
    }
}
