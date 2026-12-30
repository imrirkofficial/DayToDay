package com.robin.daytoday.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {

    @Query("SELECT * FROM accounts WHERE archived = 0 ORDER BY id ASC")
    fun observeAll(): Flow<List<Account>>

    @Query("SELECT * FROM accounts ORDER BY id ASC")
    suspend fun getAllOnce(): List<Account>

    @Query("SELECT * FROM accounts WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): Account?

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun count(): Int

    @Insert
    suspend fun insert(account: Account): Long

    @Update
    suspend fun update(account: Account)

    @Delete
    suspend fun delete(account: Account)

    @Query("UPDATE accounts SET name = :to WHERE name = :from")
    suspend fun rename(from: String, to: String)

    @Query("DELETE FROM accounts WHERE name = :name AND name <> 'Primary Account'")
    suspend fun deleteUnusedByName(name: String): Int
}

@Dao
interface TransferDao {

    @Query("SELECT * FROM transfers ORDER BY dateEpochDay DESC, createdAt DESC")
    fun observeAll(): Flow<List<Transfer>>

    @Query("SELECT * FROM transfers ORDER BY dateEpochDay DESC, createdAt DESC")
    suspend fun getAllOnce(): List<Transfer>

    @Query("SELECT COUNT(*) FROM transfers WHERE fromAccount = :name OR toAccount = :name")
    suspend fun countForAccount(name: String): Int

    @Insert
    suspend fun insert(transfer: Transfer): Long

    @Delete
    suspend fun delete(transfer: Transfer)

    @Query("UPDATE transfers SET fromAccount = :to WHERE fromAccount = :from")
    suspend fun renameFrom(from: String, to: String)

    @Query("UPDATE transfers SET toAccount = :to WHERE toAccount = :from")
    suspend fun renameTo(from: String, to: String)
}

@Dao
interface BudgetDao {

    @Query("SELECT * FROM category_budgets")
    fun observeAll(): Flow<List<CategoryBudget>>

    @Query("SELECT * FROM category_budgets")
    suspend fun getAllOnce(): List<CategoryBudget>

    @Query("SELECT * FROM category_budgets WHERE categoryId = :categoryId LIMIT 1")
    suspend fun find(categoryId: Long): CategoryBudget?

    @Insert
    suspend fun upsert(budget: CategoryBudget)

    @Query("DELETE FROM category_budgets WHERE categoryId = :categoryId")
    suspend fun delete(categoryId: Long)
}
