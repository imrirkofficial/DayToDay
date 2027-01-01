package com.robin.daytoday.ui.debts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.robin.daytoday.data.Debt
import com.robin.daytoday.data.ExpenseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DebtRow(
    val debt: Debt,
    val paidMinor: Long,
    val paymentCount: Int
) {
    val outstandingMinor: Long get() = (debt.amountMinor - paidMinor).coerceAtLeast(0L)
    val settled: Boolean get() = outstandingMinor <= 0L
    val progress: Float
        get() = if (debt.amountMinor > 0L) {
            (paidMinor.toFloat() / debt.amountMinor).coerceIn(0f, 1f)
        } else 0f
}

data class DebtsUiState(
    val rows: List<DebtRow> = emptyList(),
    val receivableMinor: Long = 0L,
    val payableMinor: Long = 0L,
    val loading: Boolean = true
)

class DebtsViewModel(private val repo: ExpenseRepository) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val uiState: StateFlow<DebtsUiState> = combine(
        repo.observeDebts(),
        repo.observeDebtPayments()
    ) { debts, payments ->
        val byDebt = payments.groupBy { it.debtId }
        val rows = debts.map { debt ->
            val list = byDebt[debt.id].orEmpty()
            DebtRow(
                debt = debt,
                paidMinor = list.sumOf { it.amountMinor },
                paymentCount = list.size
            )
        }
        DebtsUiState(
            rows = rows,
            receivableMinor = rows.filter { !it.settled && it.debt.isLent }
                .sumOf { it.outstandingMinor },
            payableMinor = rows.filter { !it.settled && !it.debt.isLent }
                .sumOf { it.outstandingMinor },
            loading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DebtsUiState())

    fun saveDebt(debt: Debt, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching { repo.saveDebt(debt) }.fold(
                onSuccess = {
                    _message.value = if (debt.id == 0L) "DEBT_ADDED" else "DEBT_UPDATED"
                    onDone()
                },
                onFailure = { _message.value = it.message ?: "Could not save" }
            )
        }
    }

    fun deleteDebt(debt: Debt) {
        viewModelScope.launch {
            repo.deleteDebt(debt)
            _message.value = "DEBT_DELETED"
        }
    }

    fun addPayment(debtId: Long, amountMinor: Long, note: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val ok = repo.addDebtPayment(debtId, amountMinor, note)
            if (ok) {
                _message.value = "PAYMENT_ADDED"
                onDone()
            } else {
                _message.value = "PAYMENT_REJECTED"
            }
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    companion object {
        fun factory(repo: ExpenseRepository) = viewModelFactory {
            initializer { DebtsViewModel(repo) }
        }
    }
}
