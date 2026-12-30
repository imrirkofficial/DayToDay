package com.robin.daytoday.ui.recurring

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.robin.daytoday.data.Category
import com.robin.daytoday.data.ExpenseRepository
import com.robin.daytoday.data.RecurringExpense
import com.robin.daytoday.util.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RecurringViewModel(
    private val repo: ExpenseRepository,
    private val context: Context
) : ViewModel() {

    val items: StateFlow<List<RecurringExpense>> = repo.observeRecurring()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categories: StateFlow<List<Category>> = repo.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val accounts: StateFlow<List<String>> = repo.observeAccountList()
        .map { list -> list.map { it.name }.ifEmpty { listOf("Primary Account") } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), listOf("Primary Account"))

    fun save(item: RecurringExpense) {
        viewModelScope.launch {
            val id = repo.saveRecurring(item)
            repo.materializeRecurring()
            // A brand-new template only knows its alarm request id after insert.
            ReminderScheduler.schedule(context, if (item.id == 0L) item.copy(id = id) else item)
        }
    }

    fun toggle(item: RecurringExpense) {
        val updated = item.copy(enabled = !item.enabled)
        viewModelScope.launch {
            repo.saveRecurring(updated)
            repo.materializeRecurring()
            ReminderScheduler.schedule(context, updated)
        }
    }

    fun delete(item: RecurringExpense) {
        viewModelScope.launch {
            repo.deleteRecurring(item)
            ReminderScheduler.cancel(context, item.id)
        }
    }

    companion object {
        fun factory(repo: ExpenseRepository, context: Context) = viewModelFactory {
            initializer { RecurringViewModel(repo, context.applicationContext) }
        }
    }
}
