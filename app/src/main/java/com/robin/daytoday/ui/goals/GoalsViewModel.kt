package com.robin.daytoday.ui.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.robin.daytoday.data.ExpenseRepository
import com.robin.daytoday.data.SavingsGoal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GoalRow(
    val goal: SavingsGoal,
    val savedMinor: Long,
    val contributionCount: Int
) {
    val progress: Float
        get() = if (goal.targetMinor > 0L) {
            (savedMinor.toFloat() / goal.targetMinor).coerceIn(0f, 1f)
        } else 0f
    val remainingMinor: Long get() = (goal.targetMinor - savedMinor).coerceAtLeast(0L)
    val completed: Boolean get() = savedMinor >= goal.targetMinor
}

data class GoalsUiState(
    val rows: List<GoalRow> = emptyList(),
    val totalSavedMinor: Long = 0L,
    val completedCount: Int = 0,
    val loading: Boolean = true
)

class GoalsViewModel(private val repo: ExpenseRepository) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val uiState: StateFlow<GoalsUiState> = combine(
        repo.observeGoals(),
        repo.observeGoalContributions()
    ) { goals, contributions ->
        val byGoal = contributions.groupBy { it.goalId }
        val rows = goals.map { goal ->
            val list = byGoal[goal.id].orEmpty()
            GoalRow(
                goal = goal,
                savedMinor = list.sumOf { it.amountMinor },
                contributionCount = list.size
            )
        }.sortedWith(
            compareBy<GoalRow> { it.completed }.thenByDescending { it.goal.createdAt }
        )
        GoalsUiState(
            rows = rows,
            totalSavedMinor = rows.sumOf { it.savedMinor },
            completedCount = rows.count { it.completed },
            loading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GoalsUiState())

    fun saveGoal(goal: SavingsGoal, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching { repo.saveGoal(goal) }.fold(
                onSuccess = {
                    _message.value = if (goal.id == 0L) "GOAL_ADDED" else "GOAL_UPDATED"
                    onDone()
                },
                onFailure = { _message.value = it.message ?: "Could not save goal" }
            )
        }
    }

    fun deleteGoal(goal: SavingsGoal) {
        viewModelScope.launch {
            repo.deleteGoal(goal)
            _message.value = "GOAL_DELETED"
        }
    }

    fun contribute(
        goal: SavingsGoal,
        amountMinor: Long,
        note: String,
        withdraw: Boolean,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            val ok = repo.addGoalContribution(
                goalId = goal.id,
                amountMinor = if (withdraw) -amountMinor else amountMinor,
                note = note
            )
            if (ok) {
                _message.value = if (withdraw) "GOAL_WITHDRAWN" else "GOAL_ADDED_MONEY"
                onDone()
            } else {
                _message.value = "INSUFFICIENT_SAVED"
            }
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    companion object {
        fun factory(repo: ExpenseRepository) = viewModelFactory {
            initializer { GoalsViewModel(repo) }
        }
    }
}
