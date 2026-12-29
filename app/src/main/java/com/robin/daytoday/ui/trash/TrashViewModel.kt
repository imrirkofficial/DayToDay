package com.robin.daytoday.ui.trash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.robin.daytoday.data.Category
import com.robin.daytoday.data.Expense
import com.robin.daytoday.data.ExpenseRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TrashViewModel(private val repo: ExpenseRepository) : ViewModel() {

    val items: StateFlow<List<Expense>> = repo.observeTrash()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categories: StateFlow<List<Category>> = repo.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        // Opening Trash is also a good moment to sweep entries older than 7 days.
        viewModelScope.launch { repo.purgeExpiredTrash() }
    }

    fun restore(id: Long) {
        viewModelScope.launch { repo.restoreFromTrash(id) }
    }

    fun deleteForever(id: Long) {
        viewModelScope.launch { repo.deleteForever(id) }
    }

    fun emptyTrash() {
        viewModelScope.launch { repo.emptyTrash() }
    }

    companion object {
        fun factory(repo: ExpenseRepository) = viewModelFactory {
            initializer { TrashViewModel(repo) }
        }
    }
}
