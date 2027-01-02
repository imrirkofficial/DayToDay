package com.robin.daytoday.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.robin.daytoday.AppSettings
import com.robin.daytoday.ThemeMode
import com.robin.daytoday.data.Category
import com.robin.daytoday.data.ExpenseRepository
import com.robin.daytoday.util.AppLanguage
import com.robin.daytoday.util.AppStrings
import com.robin.daytoday.util.AutoBackupManager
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
    val language: StateFlow<AppLanguage> = settings.language
    val autoBackupEnabled: StateFlow<Boolean> = settings.autoBackupEnabled
    val autoBackupIntervalHours: StateFlow<Long> = settings.autoBackupIntervalHours
    val biometricEnabled: StateFlow<Boolean> = settings.biometricEnabled
    val themeMode: StateFlow<ThemeMode> = settings.themeMode
    val lockTimeoutMs: StateFlow<Long> = settings.lockTimeoutMs
    val smsAutoEntryEnabled: StateFlow<Boolean> = settings.smsAutoEntryEnabled

    private val _backupTick = MutableStateFlow(0)
    val backupTick: StateFlow<Int> = _backupTick.asStateFlow()

    val trashCount: StateFlow<Int> = repo.observeTrashCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _exportIntent = MutableStateFlow<Intent?>(null)
    val exportIntent: StateFlow<Intent?> = _exportIntent.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _restartRequired = MutableStateFlow(false)
    val restartRequired: StateFlow<Boolean> = _restartRequired.asStateFlow()

    private val strings: AppStrings
        get() = AppStrings(settings.language.value)

    fun setCurrency(symbol: String) = settings.setCurrencySymbol(symbol)

    fun setBudget(minor: Long) = settings.setMonthlyBudget(minor)

    fun setLanguage(language: AppLanguage) = settings.setLanguage(language)

    fun setAutoBackupEnabled(enabled: Boolean) = settings.setAutoBackupEnabled(enabled)

    fun setAutoBackupIntervalHours(hours: Long) = settings.setAutoBackupIntervalHours(hours)

    fun setBiometricEnabled(enabled: Boolean) = settings.setBiometricEnabled(enabled)

    fun setThemeMode(mode: ThemeMode) = settings.setThemeMode(mode)

    fun setLockTimeoutMs(timeoutMs: Long) = settings.setLockTimeoutMs(timeoutMs)

    fun setSmsAutoEntryEnabled(enabled: Boolean) = settings.setSmsAutoEntryEnabled(enabled)

    fun autoBackupNow(context: Context) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            _busy.value = true
            val result = AutoBackupManager.backupNow(appContext)
            _busy.value = false
            _backupTick.value = _backupTick.value + 1
            result.fold(
                onSuccess = { _message.value = strings.backupSaved(1) },
                onFailure = { _message.value = strings.backupFailed(it.message ?: "unknown error") }
            )
        }
    }

    fun addCategory(name: String, emoji: String, colorArgb: Int) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repo.addCategory(
                Category(
                    name = trimmed,
                    colorArgb = colorArgb,
                    emoji = emoji.trim().ifBlank { "\u2022" },
                    isDefault = false
                )
            )
        }
    }

    fun updateCategory(category: Category) {
        if (category.name.isBlank()) return
        viewModelScope.launch { repo.updateCategory(category) }
    }

    fun deleteCategory(category: Category) {
        if (category.isDefault) return
        viewModelScope.launch {
            val result = repo.deleteCategory(category) ?: return@launch
            _message.value = strings.deletedCategoryMessage(
                name = category.name,
                moved = result.movedEntries,
                target = result.targetName
            )
        }
    }

    fun mergeCategory(source: Category, target: Category) {
        if (source.id == target.id) return
        viewModelScope.launch {
            val moved = repo.mergeCategory(source, target)
            _message.value = strings.mergedMessage(source.name, target.name, moved)
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            val moved = repo.deleteAllExpenses()
            _message.value = strings.movedToTrash(moved)
        }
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
            result.fold(
                onSuccess = { _message.value = strings.backupSaved(it) },
                onFailure = { _message.value = strings.backupFailed(it.message ?: "unknown error") }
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
                onFailure = {
                    _message.value = strings.restoreFailed(it.message ?: "unknown error")
                }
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
                        strings.tr("This file was already imported earlier")
                    } else {
                        strings.importResult(outcome.imported, outcome.categoriesAdded)
                    }
                },
                onFailure = { strings.importFailed(it.message ?: "unknown error") }
            )
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    companion object {
        fun factory(repo: ExpenseRepository, settings: AppSettings) = viewModelFactory {
            initializer { SettingsViewModel(repo, settings) }
        }
    }
}
