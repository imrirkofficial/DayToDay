package com.robin.daytoday.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.robin.daytoday.AppSettings
import com.robin.daytoday.data.Category
import com.robin.daytoday.data.ExpenseRepository
import com.robin.daytoday.util.BackupManager
import com.robin.daytoday.util.CsvExport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val repo: ExpenseRepository,
    private val settings: AppSettings
) : ViewModel() {

    val categories: StateFlow<List<Category>> = repo.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val currencySymbol: StateFlow<String> = settings.currencySymbol
    val monthlyBudget: StateFlow<Long> = settings.monthlyBudget

    private val _exportIntent = MutableStateFlow<Intent?>(null)
    val exportIntent: StateFlow<Intent?> = _exportIntent.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _restartRequired = MutableStateFlow(false)
    val restartRequired: StateFlow<Boolean> = _restartRequired.asStateFlow()

    fun setCurrency(symbol: String) = settings.setCurrencySymbol(symbol)

    fun setBudget(minor: Long) = settings.setMonthlyBudget(minor)

    fun addCategory(name: String, emoji: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repo.addCategory(
                Category(
                    name = trimmed,
                    colorArgb = palette.random(),
                    emoji = emoji.ifBlank { "\u2022" },
                    isDefault = false
                )
            )
        }
    }

    fun deleteCategory(category: Category) {
        if (category.isDefault) return
        viewModelScope.launch { repo.deleteCategory(category) }
    }

    fun clearAllData() {
        viewModelScope.launch { repo.deleteAllExpenses() }
    }

    fun exportCsv(context: Context) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val expenses = repo.allExpensesOnce()
            val categories = repo.categoriesOnce()
            val intent = withContext(Dispatchers.IO) {
                CsvExport.buildShareIntent(appContext, expenses, categories)
            }
            _exportIntent.value = intent
        }
    }

    fun consumeExport() {
        _exportIntent.value = null
    }

    fun backup(context: Context, uri: Uri) {
        viewModelScope.launch {
            _busy.value = true
            val result = BackupManager.backup(context, uri)
            _busy.value = false
            _message.value = result.fold(
                onSuccess = { "Backup saved ($it files)" },
                onFailure = { "Backup failed: ${it.message}" }
            )
        }
    }

    fun restore(context: Context, uri: Uri) {
        viewModelScope.launch {
            _busy.value = true
            val result = BackupManager.restore(context, uri)
            _busy.value = false
            result.fold(
                onSuccess = { _restartRequired.value = true },
                onFailure = { _message.value = "Restore failed: ${it.message}" }
            )
        }
    }

    fun importCsv(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            _busy.value = true
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val text = appContext.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: error("Could not open the selected file")
                    repo.importDayToDayCsv(text)
                }
            }
            _busy.value = false
            _message.value = result.fold(
                onSuccess = { outcome ->
                    if (outcome.alreadyImported) {
                        "This file was already imported earlier"
                    } else {
                        "Imported ${outcome.imported} entries and added ${outcome.categoriesAdded} categories"
                    }
                },
                onFailure = { "Import failed: ${it.message ?: "unknown error"}" }
            )
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    companion object {
        private val palette = listOf(
            0xFFEF5350.toInt(), 0xFF42A5F5.toInt(), 0xFFFFA726.toInt(),
            0xFFAB47BC.toInt(), 0xFF26A69A.toInt(), 0xFF7E57C2.toInt(),
            0xFF8D6E63.toInt(), 0xFF78909C.toInt()
        )

        fun factory(repo: ExpenseRepository, settings: AppSettings) = viewModelFactory {
            initializer { SettingsViewModel(repo, settings) }
        }
    }
}
