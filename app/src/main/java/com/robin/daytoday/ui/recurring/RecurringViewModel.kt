package com.robin.daytoday.ui.recurring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.robin.daytoday.data.Category
import com.robin.daytoday.data.ExpenseRepository
import com.robin.daytoday.data.RecurringExpense
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RecurringViewModel(private val repo: ExpenseRepository) : ViewModel() {

    val items: StateFlow<List<RecurringExpense>> = repo.observeRecurring()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categories: StateFlow<List<Category>> = repo.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(item: RecurringExpense) {
        viewModelScope.launch {
            repo.saveRecurring(item)
            repo.materializeRecurring()
        }
    }

    fun toggle(item: RecurringExpense) {
        viewModelScope.launch {
            repo.saveRecurring(item.copy(enabled = !item.enabled))
            repo.materializeRecurring()
        }
    }

    fun delete(item: RecurringExpense) {
        viewModelScope.launch { repo.deleteRecurring(item) }
    }

    companion object {
        fun factory(repo: ExpenseRepository) = viewModelFactory {
            initializer { RecurringViewModel(repo) }
        }
    }
}
