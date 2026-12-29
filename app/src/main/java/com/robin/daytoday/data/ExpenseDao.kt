package com.robin.daytoday.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {

    @Query("SELECT * FROM expenses ORDER BY dateEpochDay DESC, createdAt DESC")
    fun observeAll(): Flow<List<Expense>>

    @Query(
        "SELECT * FROM expenses WHERE dateEpochDay BETWEEN :fromDay AND :toDay " +
            "ORDER BY dateEpochDay DESC, createdAt DESC"
    )
    fun observeBetween(fromDay: Long, toDay: Long): Flow<List<Expense>>

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): Expense?

    @Query(
        "SELECT * FROM expenses WHERE dateEpochDay BETWEEN :fromDay AND :toDay " +
            "AND (:categoryId = -1 OR categoryId = :categoryId) " +
            "AND (:query = '' OR note LIKE '%' || :query || '%' " +
            "OR description LIKE '%' || :query || '%') " +
            "ORDER BY dateEpochDay DESC, createdAt DESC"
    )
    fun search(
        fromDay: Long,
        toDay: Long,
        categoryId: Long,
        query: String
    ): Flow<List<Expense>>

    @Query("SELECT * FROM expenses ORDER BY dateEpochDay ASC, createdAt ASC")
    suspend fun getAllOnce(): List<Expense>

    @Insert
    suspend fun insert(expense: Expense): Long

    @Insert
    suspend fun insertAll(expenses: List<Expense>)

    @Query("SELECT COUNT(*) FROM expenses WHERE importBatch = :batch")
    suspend fun countByImportBatch(batch: String): Int

    @Query("SELECT COUNT(*) FROM expenses")
    suspend fun countAll(): Int

    @Update
    suspend fun update(expense: Expense)

    @Delete
    suspend fun delete(expense: Expense)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}
