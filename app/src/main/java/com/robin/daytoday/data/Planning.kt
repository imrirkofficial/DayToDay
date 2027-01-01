package com.robin.daytoday.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A savings target. Money put aside is tracked as [GoalContribution] rows and is
 * deliberately not part of the income/expense ledger (saving is not spending).
 */
@Entity(tableName = "savings_goals")
data class SavingsGoal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val targetMinor: Long,
    /** Optional target date as epoch day; null means no deadline. */
    val deadlineEpochDay: Long? = null,
    val emoji: String = "\uD83C\uDFAF",
    val colorArgb: Int = 0xFF1B5E45.toInt(),
    val createdAt: Long = System.currentTimeMillis()
)

/** A deposit (positive) or withdrawal (negative) for one savings goal. */
@Entity(tableName = "goal_contributions")
data class GoalContribution(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val goalId: Long,
    val amountMinor: Long,
    val note: String = "",
    val dateEpochDay: Long,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Money lent to someone ([TYPE_LENT], receivable) or borrowed from someone
 * ([TYPE_BORROWED], payable). Repayments are recorded in [DebtPayment]; the
 * outstanding amount is always `amountMinor - sum(payments)`.
 */
@Entity(tableName = "debts")
data class Debt(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val person: String,
    val amountMinor: Long,
    val type: String = TYPE_LENT,
    val note: String = "",
    val dateEpochDay: Long,
    val dueEpochDay: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isLent: Boolean get() = type == TYPE_LENT

    companion object {
        const val TYPE_LENT = "LENT"
        const val TYPE_BORROWED = "BORROWED"
    }
}

@Entity(tableName = "debt_payments")
data class DebtPayment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val debtId: Long,
    val amountMinor: Long,
    val note: String = "",
    val dateEpochDay: Long,
    val createdAt: Long = System.currentTimeMillis()
)
