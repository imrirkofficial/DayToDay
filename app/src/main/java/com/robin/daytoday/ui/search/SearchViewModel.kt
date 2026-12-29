package com.robin.daytoday.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.robin.daytoday.data.Category
import com.robin.daytoday.data.Expense
import com.robin.daytoday.data.ExpenseRepository
import com.robin.daytoday.util.Money
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate

enum class RangePreset(val label: String) {
    THIS_MONTH("This month"),
    LAST_30("Last 30 days"),
    THIS_YEAR("This year"),
    ALL("All time")
}

data class SearchFilters(
    val from: LocalDate = LocalDate.now().withDayOfMonth(1),
    val to: LocalDate = LocalDate.now(),
    val categoryId: Long = -1L,
    val query: String = "",
    val type: Int = -1,
    val minText: String = "",
    val maxText: String = "",
    val account: String = "",
    val preset: RangePreset? = RangePreset.THIS_MONTH
) {
    /** -1 means "no lower bound". */
    val minMinor: Long get() = if (minText.isBlank()) -1L else Money.parseToMinor(minText)

    /** -1 means "no upper bound". */
    val maxMinor: Long get() = if (maxText.isBlank()) -1L else Money.parseToMinor(maxText)

    val isDefault: Boolean
        get() = query.isBlank() && categoryId == -1L && type == -1 &&
            minText.isBlank() && maxText.isBlank() && account.isEmpty()

    fun matchesRange(preset: RangePreset, today: LocalDate): Boolean = when (preset) {
        RangePreset.THIS_MONTH -> from == today.withDayOfMonth(1) && to == today
        RangePreset.LAST_30 -> from == today.minusDays(29) && to == today
        RangePreset.THIS_YEAR -> from == today.withDayOfYear(1) && to == today
        RangePreset.ALL -> from == LocalDate.of(1970, 1, 1) && to == LocalDate.of(2100, 1, 1)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModel(private val repo: ExpenseRepository) : ViewModel() {

    private val _filters = MutableStateFlow(SearchFilters())
    val filters: StateFlow<SearchFilters> = _filters.asStateFlow()

    val categories: StateFlow<List<Category>> = repo.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val accounts: StateFlow<List<String>> = repo.observeAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val results: StateFlow<List<Expense>> = _filters
        .flatMapLatest { f ->
            repo.search(
                fromDay = f.from.toEpochDay(),
                toDay = f.to.toEpochDay(),
                categoryId = f.categoryId,
                type = f.type,
                minMinor = f.minMinor,
                maxMinor = f.maxMinor,
                account = f.account,
                query = f.query
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setQuery(value: String) {
        _filters.update { it.copy(query = value) }
    }

    fun setCategory(id: Long) {
        _filters.update { it.copy(categoryId = id) }
    }

    /** -1 = all types, 0 = expense, 1 = income. */
    fun setType(type: Int) {
        _filters.update { it.copy(type = type) }
    }

    fun setMinAmount(value: String) {
        val normalized = sanitizeAmount(value) ?: return
        _filters.update { it.copy(minText = normalized) }
    }

    fun setMaxAmount(value: String) {
        val normalized = sanitizeAmount(value) ?: return
        _filters.update { it.copy(maxText = normalized) }
    }

    fun setAccount(account: String) {
        _filters.update { it.copy(account = account) }
    }

    fun applyPreset(preset: RangePreset) {
        val today = LocalDate.now()
        val range = when (preset) {
            RangePreset.THIS_MONTH -> today.withDayOfMonth(1) to today
            RangePreset.LAST_30 -> today.minusDays(29) to today
            RangePreset.THIS_YEAR -> today.withDayOfYear(1) to today
            RangePreset.ALL -> LocalDate.of(1970, 1, 1) to LocalDate.of(2100, 1, 1)
        }
        _filters.update {
            it.copy(from = range.first, to = range.second, preset = preset)
        }
    }

    fun setFrom(date: LocalDate) {
        _filters.update {
            it.copy(from = date, to = if (date.isAfter(it.to)) date else it.to, preset = null)
        }
    }

    fun setTo(date: LocalDate) {
        _filters.update {
            it.copy(to = date, from = if (date.isBefore(it.from)) date else it.from, preset = null)
        }
    }

    fun resetFilters() {
        _filters.value = SearchFilters()
    }

    private fun sanitizeAmount(value: String): String? {
        val normalized = Money.toAsciiDigits(value).trim()
        return if (normalized.isEmpty() || normalized.matches(amountRegex)) normalized else null
    }

    companion object {
        private val amountRegex = Regex("^\\d{0,9}(\\.\\d{0,2})?$")

        fun factory(repo: ExpenseRepository) = viewModelFactory {
            initializer { SearchViewModel(repo) }
        }
    }
}
