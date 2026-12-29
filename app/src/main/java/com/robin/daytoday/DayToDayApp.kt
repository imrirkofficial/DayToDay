package com.robin.daytoday

import android.app.Application
import android.content.Context
import com.robin.daytoday.data.AppDatabase
import com.robin.daytoday.data.ExpenseRepository
import com.robin.daytoday.util.AppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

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

    private companion object {
        const val KEY_CURRENCY = "currency_symbol"
        const val KEY_BUDGET = "monthly_budget"
        const val KEY_LANGUAGE = "language"
    }
}

class AppContainer(context: Context) {
    private val database = AppDatabase.get(context)
    val repository = ExpenseRepository(
        database.expenseDao(),
        database.categoryDao(),
        database.recurringDao()
    )
    val settings = AppSettings(context)
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun bootstrap() {
        scope.launch {
            repository.seedDefaultsIfEmpty()
            repository.purgeExpiredTrash()
            repository.materializeRecurring()
        }
    }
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
