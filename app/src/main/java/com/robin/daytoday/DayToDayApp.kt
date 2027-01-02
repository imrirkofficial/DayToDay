package com.robin.daytoday

import android.app.Application
import android.content.Context
import com.robin.daytoday.data.AppDatabase
import com.robin.daytoday.data.ExpenseRepository
import com.robin.daytoday.util.AppLanguage
import com.robin.daytoday.util.AutoBackupManager
import com.robin.daytoday.util.ReceiptStore
import com.robin.daytoday.util.ReminderScheduler
import com.robin.daytoday.widget.DayToDayWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class ThemeMode(val code: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromCode(code: String?): ThemeMode =
            entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

/** Simple preferences holder. Kept dependency free on purpose. */
class AppSettings(context: Context) {

    private val prefs = context.getSharedPreferences("daytoday.settings", Context.MODE_PRIVATE)

    private val _currencySymbol = MutableStateFlow(prefs.getString(KEY_CURRENCY, "\u09F3") ?: "\u09F3")
    val currencySymbol: StateFlow<String> = _currencySymbol.asStateFlow()

    private val _monthlyBudget = MutableStateFlow(prefs.getLong(KEY_BUDGET, 0L))
    val monthlyBudget: StateFlow<Long> = _monthlyBudget.asStateFlow()

    // Bengali is the default; users who prefer English can switch in Settings.
    private val _language = MutableStateFlow(
        AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, null))
    )
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _autoBackupEnabled = MutableStateFlow(prefs.getBoolean(KEY_AUTO_BACKUP, true))
    val autoBackupEnabled: StateFlow<Boolean> = _autoBackupEnabled.asStateFlow()

    private val _autoBackupIntervalHours = MutableStateFlow(prefs.getLong(KEY_AUTO_INTERVAL, 24L))
    val autoBackupIntervalHours: StateFlow<Long> = _autoBackupIntervalHours.asStateFlow()

    private val _biometricEnabled = MutableStateFlow(prefs.getBoolean(KEY_BIOMETRIC, true))
    val biometricEnabled: StateFlow<Boolean> = _biometricEnabled.asStateFlow()

    private val _themeMode = MutableStateFlow(
        ThemeMode.fromCode(prefs.getString(KEY_THEME_MODE, null))
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _lockTimeoutMs = MutableStateFlow(
        prefs.getLong(KEY_LOCK_TIMEOUT, DEFAULT_LOCK_TIMEOUT_MS).coerceAtLeast(0L)
    )
    val lockTimeoutMs: StateFlow<Long> = _lockTimeoutMs.asStateFlow()

    private val _smsAutoEntryEnabled = MutableStateFlow(prefs.getBoolean(KEY_SMS_AUTO_ENTRY, false))
    val smsAutoEntryEnabled: StateFlow<Boolean> = _smsAutoEntryEnabled.asStateFlow()

    fun setSmsAutoEntryEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SMS_AUTO_ENTRY, enabled).apply()
        _smsAutoEntryEnabled.value = enabled
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.code).apply()
        _themeMode.value = mode
    }

    fun setLockTimeoutMs(timeoutMs: Long) {
        val value = timeoutMs.coerceAtLeast(0L)
        prefs.edit().putLong(KEY_LOCK_TIMEOUT, value).apply()
        _lockTimeoutMs.value = value
    }

    fun setCurrencySymbol(symbol: String) {
        prefs.edit().putString(KEY_CURRENCY, symbol).apply()
        _currencySymbol.value = symbol
    }

    fun setMonthlyBudget(minor: Long) {
        prefs.edit().putLong(KEY_BUDGET, minor).apply()
        _monthlyBudget.value = minor
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
        _language.value = language
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_BACKUP, enabled).apply()
        _autoBackupEnabled.value = enabled
    }

    fun setAutoBackupIntervalHours(hours: Long) {
        prefs.edit().putLong(KEY_AUTO_INTERVAL, hours).apply()
        _autoBackupIntervalHours.value = hours
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC, enabled).apply()
        _biometricEnabled.value = enabled
    }

    private companion object {
        const val KEY_CURRENCY = "currency_symbol"
        const val KEY_BUDGET = "monthly_budget"
        const val KEY_LANGUAGE = "language"
        const val KEY_AUTO_BACKUP = "auto_backup_enabled"
        const val KEY_AUTO_INTERVAL = "auto_backup_interval_hours"
        const val KEY_BIOMETRIC = "biometric_enabled"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_LOCK_TIMEOUT = "lock_timeout_ms"
        const val KEY_SMS_AUTO_ENTRY = "sms_auto_entry_enabled"
        const val DEFAULT_LOCK_TIMEOUT_MS = 30_000L
    }
}

class AppContainer(private val context: Context) {
    private val database = AppDatabase.get(context)
    val repository = ExpenseRepository(
        database.expenseDao(),
        database.categoryDao(),
        database.recurringDao(),
        database.accountDao(),
        database.transferDao(),
        database.budgetDao(),
        database.goalDao(),
        database.debtDao()
    )
    val settings = AppSettings(context)
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun bootstrap() {
        ReminderScheduler.ensureChannel(context)
        scope.launch {
            repository.seedDefaultsIfEmpty()
            repository.seedAccountsIfEmpty()
            repository.purgeExpiredTrash()
            runCatching {
                ReceiptStore.cleanupOrphans(context, repository.receiptPathsOnce())
            }
            repository.materializeRecurring()
            repository.seedAccountsIfEmpty()
            ReminderScheduler.scheduleAll(context)
            autoBackupIfDue()
        }
        // Keep the home-screen widget in sync with the current month's totals.
        scope.launch {
            combine(
                repository.observeAllExpenses(),
                settings.currencySymbol,
                settings.language
            ) { expenses, symbol, language ->
                val now = LocalDate.now()
                val month = now.withDayOfMonth(1)
                val start = month.toEpochDay()
                val end = month.plusMonths(1).minusDays(1).toEpochDay()
                val inMonth = expenses.filter { it.dateEpochDay in start..end }
                WidgetSnapshot(
                    incomeMinor = inMonth.filter { it.isIncome }.sumOf { it.amountMinor },
                    expenseMinor = inMonth.filter { !it.isIncome }.sumOf { it.amountMinor },
                    symbol = symbol,
                    language = language
                )
            }.collect { snapshot ->
                DayToDayWidget.updateAll(context, snapshot)
            }
        }
    }

    /** Rotating local backup, throttled to the configured interval. */
    fun autoBackupIfDue() {
        if (!settings.autoBackupEnabled.value) return
        val interval = settings.autoBackupIntervalHours.value
        scope.launch { AutoBackupManager.maybeRun(context, interval) }
    }
}

data class WidgetSnapshot(
    val incomeMinor: Long,
    val expenseMinor: Long,
    val symbol: String,
    val language: AppLanguage
) {
    val netMinor: Long get() = incomeMinor - expenseMinor
}

class DayToDayApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this).also { it.bootstrap() }
    }
}

/** Convenience for composables. */
val Context.appContainer: AppContainer
    get() = (applicationContext as DayToDayApp).container
