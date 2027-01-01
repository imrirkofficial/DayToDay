package com.robin.daytoday.ui.entry

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.robin.daytoday.data.Category
import com.robin.daytoday.data.Expense
import com.robin.daytoday.data.ExpenseRepository
import com.robin.daytoday.util.Money
import com.robin.daytoday.util.ReceiptStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class EntryError { AMOUNT, CATEGORY }

data class EntryUiState(
    val isEditing: Boolean = false,
    val amountText: String = "",
    val note: String = "",
    val description: String = "",
    val account: String = "Primary Account",
    val isIncome: Boolean = false,
    val categoryId: Long = -1L,
    val date: LocalDate = LocalDate.now(),
    val categories: List<Category> = emptyList(),
    val accounts: List<String> = listOf("Primary Account"),
    val receiptPath: String = "",
    val receiptBusy: Boolean = false,
    val receiptError: Boolean = false,
    val error: EntryError? = null,
    val saved: Boolean = false,
    val deleted: Boolean = false,
    val deletedId: Long = 0L,
    val loading: Boolean = true
)

class EntryViewModel(
    private val repo: ExpenseRepository,
    private val appContext: Context,
    private val expenseId: Long,
    initialIncome: Boolean = false
) : ViewModel() {

    private val _state = MutableStateFlow(EntryUiState())
    val state: StateFlow<EntryUiState> = _state.asStateFlow()

    private var existingExpense: Expense? = null

    init {
        viewModelScope.launch {
            val categories = repo.categoriesOnce()
            val accountNames = repo.accountsOnce().map { it.name }
                .ifEmpty { listOf("Primary Account") }
            val existing = if (expenseId > 0L) repo.expenseById(expenseId) else null
            existingExpense = existing
            val defaultAccount = "Primary Account".takeIf { it in accountNames }
                ?: accountNames.firstOrNull()
                ?: "Primary Account"
            _state.update {
                it.copy(
                    categories = categories,
                    accounts = accountNames,
                    isEditing = existing != null,
                    amountText = existing?.let { e -> Money.formatPlain(e.amountMinor) } ?: "",
                    note = existing?.note ?: "",
                    description = existing?.description ?: "",
                    account = existing?.account ?: defaultAccount,
                    isIncome = existing?.isIncome ?: initialIncome,
                    categoryId = existing?.categoryId ?: categories.firstOrNull()?.id ?: -1L,
                    date = existing?.let { e -> LocalDate.ofEpochDay(e.dateEpochDay) } ?: LocalDate.now(),
                    receiptPath = existing?.receiptPath ?: "",
                    loading = false
                )
            }
        }
    }

    fun onAmountChange(value: String) {
        // Accept Bengali digits from the keyboard and normalise them to ASCII.
        val normalized = Money.toAsciiDigits(value)
        if (normalized.isEmpty() || normalized.matches(Regex("^\\d{0,9}(\\.\\d{0,2})?$"))) {
            _state.update { it.copy(amountText = normalized, error = null) }
        }
    }

    fun onNoteChange(value: String) {
        _state.update { it.copy(note = value.take(120)) }
    }

    fun onDescriptionChange(value: String) {
        _state.update { it.copy(description = value.take(500)) }
    }

    fun onAccountChange(value: String) {
        _state.update { it.copy(account = value.take(40)) }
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

    fun attachReceipt(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(receiptBusy = true, receiptError = false) }
            ReceiptStore.import(appContext, uri).fold(
                onSuccess = { name ->
                    _state.update {
                        it.copy(receiptPath = name, receiptBusy = false, receiptError = false)
                    }
                },
                onFailure = {
                    _state.update { it.copy(receiptBusy = false, receiptError = true) }
                }
            )
        }
    }

    fun removeReceipt() {
        _state.update { it.copy(receiptPath = "", receiptError = false) }
    }

    fun save() {
        val current = _state.value
        val minor = Money.parseToMinor(current.amountText)
        when {
            minor <= 0L -> _state.update { it.copy(error = EntryError.AMOUNT) }
            current.categoryId <= 0L -> _state.update { it.copy(error = EntryError.CATEGORY) }
            else -> viewModelScope.launch {
                val original = existingExpense
                val account = current.account.trim().ifBlank { "Primary Account" }
                val entry = if (original != null) {
                    original.copy(
                        amountMinor = minor,
                        categoryId = current.categoryId,
                        note = current.note.trim(),
                        description = current.description.trim(),
                        account = account,
                        isIncome = current.isIncome,
                        dateEpochDay = current.date.toEpochDay(),
                        receiptPath = current.receiptPath
                    )
                } else {
                    Expense(
                        amountMinor = minor,
                        categoryId = current.categoryId,
                        note = current.note.trim(),
                        description = current.description.trim(),
                        account = account,
                        isIncome = current.isIncome,
                        dateEpochDay = current.date.toEpochDay(),
                        receiptPath = current.receiptPath
                    )
                }
                repo.save(entry)
                val oldReceipt = original?.receiptPath.orEmpty()
                if (oldReceipt.isNotBlank() && oldReceipt != current.receiptPath) {
                    ReceiptStore.delete(appContext, oldReceipt)
                }
                _state.update { it.copy(saved = true) }
            }
        }
    }

    /** Soft deletes the entry (moves it to Trash; it can be undone for 7 days). */
    fun delete() {
        if (expenseId <= 0L) return
        viewModelScope.launch {
            repo.expenseById(expenseId)?.let { repo.delete(it) }
            _state.update { it.copy(deleted = true, deletedId = expenseId) }
        }
    }

    companion object {
        fun factory(
            repo: ExpenseRepository,
            context: Context,
            expenseId: Long,
            initialIncome: Boolean = false
        ) = viewModelFactory {
            initializer {
                EntryViewModel(repo, context.applicationContext, expenseId, initialIncome)
            }
        }
    }
}
