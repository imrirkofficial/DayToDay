package com.robin.daytoday.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.robin.daytoday.data.ExpenseRepository
import com.robin.daytoday.ui.home.CategoryTotal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth

data class MonthTotals(
    val month: YearMonth,
    val incomeMinor: Long,
    val expenseMinor: Long
)

data class StatsUiState(
    val month: YearMonth = YearMonth.now(),
    val totalMinor: Long = 0L,
    val incomeMinor: Long = 0L,
    val count: Int = 0,
    val averagePerActiveDayMinor: Long = 0L,
    val highestDay: Pair<Long, Long>? = null,
    val byCategory: List<CategoryTotal> = emptyList(),
    val dailyTotals: List<Pair<Int, Long>> = emptyList(),
    val trend: List<MonthTotals> = emptyList(),
    val yearTrend: List<MonthTotals> = emptyList(),
    val previousExpenseMinor: Long = 0L,
    val noSpendDays: Int = 0,
    val periodDays: Int = 0,
    val projectedExpenseMinor: Long = 0L,
    val loading: Boolean = true
) {
    val netMinor: Long get() = incomeMinor - totalMinor
}

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModel(private val repo: ExpenseRepository) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())

    val uiState: StateFlow<StatsUiState> = month
        .flatMapLatest { current ->
            val from = current.atDay(1).toEpochDay()
            val to = current.atEndOfMonth().toEpochDay()
            combine(
                repo.observeExpensesBetween(from, to),
                repo.observeCategories(),
                repo.observeAllExpenses()
            ) { expenses, categories, allExpenses ->
                val byId = categories.associateBy { it.id }
                val spending = expenses.filter { !it.isIncome }
                val daily = spending
                    .groupBy { it.dateEpochDay }
                    .map { (day, list) -> day to list.sumOf { e -> e.amountMinor } }
                    .sortedByDescending { it.second }
                val spentMinor = spending.sumOf { it.amountMinor }
                val byMonth = allExpenses.groupBy {
                    YearMonth.from(LocalDate.ofEpochDay(it.dateEpochDay))
                }
                val trend = (5 downTo 0).map { offset ->
                    val m = current.minusMonths(offset.toLong())
                    val list = byMonth[m].orEmpty()
                    MonthTotals(
                        month = m,
                        incomeMinor = list.filter { it.isIncome }.sumOf { it.amountMinor },
                        expenseMinor = list.filter { !it.isIncome }.sumOf { it.amountMinor }
                    )
                }
                val yearTrend = (1..12).map { monthNumber ->
                    val m = YearMonth.of(current.year, monthNumber)
                    val list = byMonth[m].orEmpty()
                    MonthTotals(
                        month = m,
                        incomeMinor = list.filter { it.isIncome }.sumOf { it.amountMinor },
                        expenseMinor = list.filter { !it.isIncome }.sumOf { it.amountMinor }
                    )
                }
                val previous = current.minusMonths(1)
                val previousExpense = byMonth[previous].orEmpty()
                    .filter { !it.isIncome }
                    .sumOf { it.amountMinor }
                val today = LocalDate.now()
                val isCurrentMonth = current == YearMonth.from(today)
                val periodDays = if (isCurrentMonth) today.dayOfMonth.coerceAtMost(current.lengthOfMonth())
                else current.lengthOfMonth()
                val spendingDays = spending
                    .map { LocalDate.ofEpochDay(it.dateEpochDay).dayOfMonth }
                    .toSet()
                val noSpendDays = (1..periodDays).count { it !in spendingDays }
                val projected = if (periodDays > 0) {
                    (spentMinor.toDouble() * current.lengthOfMonth() / periodDays).toLong()
                } else 0L

                StatsUiState(
                    month = current,
                    totalMinor = spentMinor,
                    incomeMinor = expenses.filter { it.isIncome }.sumOf { it.amountMinor },
                    count = expenses.size,
                    averagePerActiveDayMinor = if (daily.isEmpty()) 0L
                    else spentMinor / daily.size,
                    highestDay = daily.firstOrNull(),
                    byCategory = spending
                        .groupBy { it.categoryId }
                        .mapNotNull { (id, list) ->
                            byId[id]?.let { c -> CategoryTotal(c, list.sumOf { it.amountMinor }) }
                        }
                        .sortedByDescending { it.totalMinor },
                    dailyTotals = daily
                        .map { (epochDay, total) ->
                            java.time.LocalDate.ofEpochDay(epochDay).dayOfMonth to total
                        }
                        .sortedBy { it.first },
                    trend = trend,
                    yearTrend = yearTrend,
                    previousExpenseMinor = previousExpense,
                    noSpendDays = noSpendDays,
                    periodDays = periodDays,
                    projectedExpenseMinor = projected,
                    loading = false
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    fun previousMonth() {
        month.value = month.value.minusMonths(1)
    }

    fun nextMonth() {
        month.value = month.value.plusMonths(1)
    }

    companion object {
        fun factory(repo: ExpenseRepository) = viewModelFactory {
            initializer { StatsViewModel(repo) }
        }
    }
}
