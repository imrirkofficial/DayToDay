package com.robin.daytoday.ui.entry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.robin.daytoday.data.Category
import com.robin.daytoday.data.Expense
import com.robin.daytoday.data.ExpenseRepository
import com.robin.daytoday.util.Money
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class EntryUiState(
    val isEditing: Boolean = false,
    val amountText: String = "",
    val note: String = "",
    val description: String = "",
    val isIncome: Boolean = false,
    val categoryId: Long = -1L,
    val date: LocalDate = LocalDate.now(),
    val categories: List<Category> = emptyList(),
    val error: String? = null,
    val saved: Boolean = false,
    val deleted: Boolean = false,
    val loading: Boolean = true
)

class EntryViewModel(
    private val repo: ExpenseRepository,
    private val expenseId: Long
) : ViewModel() {

    private val _state = MutableStateFlow(EntryUiState())
    val state: StateFlow<EntryUiState> = _state.asStateFlow()

    private var existingExpense: Expense? = null

    init {
        viewModelScope.launch {
            val categories = repo.categoriesOnce()
            val existing = if (expenseId > 0L) repo.expenseById(expenseId) else null
            existingExpense = existing
            _state.update {
                it.copy(
                    categories = categories,
                    isEditing = existing != null,
                    amountText = existing?.let { e -> Money.formatPlain(e.amountMinor) } ?: "",
                    note = existing?.note ?: "",
                    description = existing?.description ?: "",
                    isIncome = existing?.isIncome ?: false,
                    categoryId = existing?.categoryId ?: categories.firstOrNull()?.id ?: -1L,
                    date = existing?.let { e -> LocalDate.ofEpochDay(e.dateEpochDay) } ?: LocalDate.now(),
                    loading = false
                )
            }
        }
    }

    fun onAmountChange(value: String) {
        if (value.isEmpty() || value.matches(Regex("^\\d{0,9}(\\.\\d{0,2})?$"))) {
            _state.update { it.copy(amountText = value, error = null) }
        }
    }

    fun onNoteChange(value: String) {
        _state.update { it.copy(note = value.take(120)) }
    }

    fun onDescriptionChange(value: String) {
        _state.update { it.copy(description = value.take(500)) }
    }

    fun onTypeChange(income: Boolean) {
        _state.update { it.copy(isIncome = income, error = null) }
    }

    fun onCategorySelect(id: Long) {
        _state.update { it.copy(categoryId = id, error = null) }
    }

    fun onDateChange(date: LocalDate) {
        _state.update { it.copy(date = date) }
    }

    fun save() {
        val current = _state.value
        val minor = Money.parseToMinor(current.amountText)
        when {
            minor <= 0L -> _state.update { it.copy(error = "Enter an amount greater than zero") }
            current.categoryId <= 0L -> _state.update { it.copy(error = "Pick a category") }
            else -> viewModelScope.launch {
                val original = existingExpense
                val entry = if (original != null) {
                    original.copy(
                        amountMinor = minor,
                        categoryId = current.categoryId,
                        note = current.note.trim(),
                        description = current.description.trim(),
                        isIncome = current.isIncome,
                        dateEpochDay = current.date.toEpochDay()
                    )
                } else {
                    Expense(
                        amountMinor = minor,
                        categoryId = current.categoryId,
                        note = current.note.trim(),
                        description = current.description.trim(),
                        isIncome = current.isIncome,
                        dateEpochDay = current.date.toEpochDay()
                    )
                }
                repo.save(entry)
                _state.update { it.copy(saved = true) }
            }
        }
    }

    fun delete() {
        if (expenseId <= 0L) return
        viewModelScope.launch {
            repo.expenseById(expenseId)?.let { repo.delete(it) }
            _state.update { it.copy(deleted = true) }
        }
    }

    companion object {
        fun factory(repo: ExpenseRepository, expenseId: Long) = viewModelFactory {
            initializer { EntryViewModel(repo, expenseId) }
        }
    }
}
