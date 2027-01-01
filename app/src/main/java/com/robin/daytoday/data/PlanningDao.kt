package com.robin.daytoday.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {

    @Query("SELECT * FROM savings_goals ORDER BY createdAt DESC, id DESC")
    fun observeGoals(): Flow<List<SavingsGoal>>

    @Query("SELECT * FROM goal_contributions ORDER BY dateEpochDay DESC, createdAt DESC")
    fun observeContributions(): Flow<List<GoalContribution>>

    @Query("SELECT * FROM savings_goals WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): SavingsGoal?

    @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM goal_contributions WHERE goalId = :goalId")
    suspend fun savedFor(goalId: Long): Long

    @Insert
    suspend fun insertGoal(goal: SavingsGoal): Long

    @Update
    suspend fun updateGoal(goal: SavingsGoal)

    @Delete
    suspend fun deleteGoal(goal: SavingsGoal)

    @Insert
    suspend fun insertContribution(contribution: GoalContribution): Long

    @Query("DELETE FROM goal_contributions WHERE goalId = :goalId")
    suspend fun deleteContributions(goalId: Long)
}

@Dao
interface DebtDao {

    @Query("SELECT * FROM debts ORDER BY dateEpochDay DESC, createdAt DESC")
    fun observeDebts(): Flow<List<Debt>>

    @Query("SELECT * FROM debt_payments ORDER BY dateEpochDay DESC, createdAt DESC")
    fun observePayments(): Flow<List<DebtPayment>>

    @Query("SELECT * FROM debts WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): Debt?

    @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM debt_payments WHERE debtId = :debtId")
    suspend fun paidFor(debtId: Long): Long

    @Insert
    suspend fun insertDebt(debt: Debt): Long

    @Update
    suspend fun updateDebt(debt: Debt)

    @Delete
    suspend fun deleteDebt(debt: Debt)

    @Insert
    suspend fun insertPayment(payment: DebtPayment): Long

    @Query("DELETE FROM debt_payments WHERE debtId = :debtId")
    suspend fun deletePayments(debtId: Long)
}
