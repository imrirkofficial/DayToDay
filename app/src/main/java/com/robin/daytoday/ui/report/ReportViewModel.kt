package com.robin.daytoday.ui.report

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.robin.daytoday.AppSettings
import com.robin.daytoday.data.Account
import com.robin.daytoday.data.Category
import com.robin.daytoday.data.Expense
import com.robin.daytoday.data.ExpenseRepository
import com.robin.daytoday.data.Transfer
import com.robin.daytoday.util.AppLanguage
import com.robin.daytoday.util.AppStrings
import com.robin.daytoday.util.ReportBuilder
import com.robin.daytoday.util.ReportData
import com.robin.daytoday.util.ReportExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReportUiState(
    val monthly: Boolean = true,
    val data: ReportData? = null,
    val symbol: String = "\u09F3",
    val loading: Boolean = true
)

private data class RawReport(
    val expenses: List<Expense>,
    val categories: List<Category>,
    val accounts: List<Account>,
    val transfers: List<Transfer>
)

class ReportViewModel(
    private val repo: ExpenseRepository,
    private val settings: AppSettings
) : ViewModel() {

    private val monthly = MutableStateFlow(true)

    private val _exportIntent = MutableStateFlow<Intent?>(null)
    val exportIntent: StateFlow<Intent?> = _exportIntent.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val raw = combine(
        repo.observeAllExpenses(),
        repo.observeCategories(),
        repo.observeAccountList(),
        repo.observeTransfers()
    ) { expenses, categories, accounts, transfers ->
        RawReport(expenses, categories, accounts, transfers)
    }

    val uiState: StateFlow<ReportUiState> = combine(
        raw,
        monthly,
        settings.language,
        settings.currencySymbol
    ) { data, isMonthly, language, symbol ->
        val strings = AppStrings(language)
        ReportUiState(
            monthly = isMonthly,
            data = ReportBuilder.build(
                monthly = isMonthly,
                expenses = data.expenses,
                categories = data.categories,
                accounts = data.accounts,
                transfers = data.transfers,
                strings = strings
            ),
            symbol = symbol,
            loading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportUiState())

    fun setMonthly(value: Boolean) {
        monthly.value = value
    }

    fun exportPdf(context: Context) {
        export(context) { ctx, data, strings ->
            ReportExporter.exportPdf(ctx, data, strings)
        }
    }

    fun exportXlsx(context: Context) {
        export(context) { ctx, data, strings ->
            ReportExporter.exportXlsx(ctx, data, strings)
        }
    }

    private fun export(
        context: Context,
        build: (Context, ReportData, AppStrings) -> Intent
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val state = uiState.value
            val data = state.data ?: return@launch
            val strings = AppStrings(settings.language.value)
            val result = withContext(Dispatchers.IO) {
                runCatching { build(appContext, data, strings) }
            }
            result.fold(
                onSuccess = { _exportIntent.value = it },
                onFailure = {
                    _message.value = strings.format(
                        "Report export failed: %s",
                        it.message ?: "unknown error"
                    )
                }
            )
        }
    }

    fun consumeExport() {
        _exportIntent.value = null
    }

    fun consumeMessage() {
        _message.value = null
    }

    companion object {
        fun factory(repo: ExpenseRepository, settings: AppSettings) = viewModelFactory {
            initializer { ReportViewModel(repo, settings) }
        }
    }
}
