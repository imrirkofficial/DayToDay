package com.robin.daytoday.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.robin.daytoday.AppSettings
import com.robin.daytoday.data.Category
import com.robin.daytoday.data.Expense
import com.robin.daytoday.data.ExpenseRepository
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
    val loading: Boolean = true
) {
    val netMinor: Long get() = incomeMinor - totalMinor
    val budgetRemainingMinor: Long get() = budgetMinor - totalMinor
    val overBudget: Boolean get() = budgetMinor > 0L && totalMinor > budgetMinor
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val repo: ExpenseRepository,
    private val settings: AppSettings
) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())

    val uiState: StateFlow<HomeUiState> = month
        .flatMapLatest { current ->
            val from = current.atDay(1).toEpochDay()
            val to = current.atEndOfMonth().toEpochDay()
            combine(
                repo.observeExpensesBetween(from, to),
                repo.observeCategories(),
                settings.monthlyBudget
            ) { expenses, categories, budget ->
                val byId = categories.associateBy { it.id }
                val today = LocalDate.now().toEpochDay()
                val spending = expenses.filter { !it.isIncome }
                HomeUiState(
                    month = current,
                    totalMinor = spending.sumOf { it.amountMinor },
                    incomeMinor = expenses.filter { it.isIncome }.sumOf { it.amountMinor },
                    todayTotalMinor = spending
                        .filter { it.dateEpochDay == today }
                        .sumOf { it.amountMinor },
                    budgetMinor = budget,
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
                    loading = false
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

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
