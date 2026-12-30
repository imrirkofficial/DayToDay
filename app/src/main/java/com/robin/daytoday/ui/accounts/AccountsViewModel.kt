package com.robin.daytoday.ui.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.robin.daytoday.data.Account
import com.robin.daytoday.data.ExpenseRepository
import com.robin.daytoday.data.Transfer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AccountRow(
    val account: Account,
    val balanceMinor: Long,
    val entryCount: Int
)

data class AccountsUiState(
    val accounts: List<AccountRow> = emptyList(),
    val transfers: List<Transfer> = emptyList(),
    val loading: Boolean = true
) {
    val totalBalanceMinor: Long get() = accounts.sumOf { it.balanceMinor }
}

class AccountsViewModel(private val repo: ExpenseRepository) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val uiState: StateFlow<AccountsUiState> = combine(
        repo.observeAccountList(),
        repo.observeAllExpenses(),
        repo.observeTransfers()
    ) { accounts, expenses, transfers ->
        val balances = accounts.associate { it.name to it.openingBalanceMinor }.toMutableMap()
        val counts = mutableMapOf<String, Int>()
        expenses.forEach { e ->
            val delta = if (e.isIncome) e.amountMinor else -e.amountMinor
            balances[e.account] = (balances[e.account] ?: 0L) + delta
            counts[e.account] = (counts[e.account] ?: 0) + 1
        }
        transfers.forEach { t ->
            balances[t.fromAccount] = (balances[t.fromAccount] ?: 0L) - t.amountMinor
            balances[t.toAccount] = (balances[t.toAccount] ?: 0L) + t.amountMinor
        }
        AccountsUiState(
            accounts = accounts.map { acc ->
                AccountRow(
                    account = acc,
                    balanceMinor = balances[acc.name] ?: acc.openingBalanceMinor,
                    entryCount = counts[acc.name] ?: 0
                )
            },
            transfers = transfers,
            loading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccountsUiState())

    fun saveAccount(account: Account, onDone: () -> Unit) {
        viewModelScope.launch {
            val result = runCatching { repo.saveAccount(account) }
            result.fold(
                onSuccess = { onDone() },
                onFailure = {
                    _message.value = when (it.message) {
                        "Duplicate account" -> "DUPLICATE"
                        "Account name is required" -> "NAME_REQUIRED"
                        else -> it.message ?: "Could not save account"
                    }
                }
            )
        }
    }

    fun deleteAccount(account: Account, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            if (account.name == Account.DEFAULT_NAME) {
                _message.value = "PRIMARY"
                onResult(false)
                return@launch
            }
            val removed = repo.deleteAccount(account)
            _message.value = if (removed) "DELETED" else "IN_USE"
            onResult(removed)
        }
    }

    fun addTransfer(transfer: Transfer, onDone: () -> Unit) {
        viewModelScope.launch {
            repo.addTransfer(transfer)
            _message.value = "TRANSFER_SAVED"
            onDone()
        }
    }

    fun deleteTransfer(transfer: Transfer) {
        viewModelScope.launch {
            repo.deleteTransfer(transfer)
            _message.value = "TRANSFER_DELETED"
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    companion object {
        fun factory(repo: ExpenseRepository) = viewModelFactory {
            initializer { AccountsViewModel(repo) }
        }
    }
}
