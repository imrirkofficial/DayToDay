package com.robin.daytoday.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringDao {

    @Query("SELECT * FROM recurring ORDER BY dayOfMonth ASC, id ASC")
    fun observeAll(): Flow<List<RecurringExpense>>

    @Query("SELECT * FROM recurring ORDER BY dayOfMonth ASC, id ASC")
    suspend fun getAllOnce(): List<RecurringExpense>

    @Query("SELECT * FROM recurring WHERE enabled = 1")
    suspend fun enabledOnce(): List<RecurringExpense>

    @Query("SELECT * FROM recurring WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): RecurringExpense?

    @Insert
    suspend fun insert(item: RecurringExpense): Long

    @Update
    suspend fun update(item: RecurringExpense)

    @Delete
    suspend fun delete(item: RecurringExpense)

    @Query("UPDATE recurring SET categoryId = :toId WHERE categoryId = :fromId")
    suspend fun reassignCategory(fromId: Long, toId: Long)

    @Query("UPDATE recurring SET account = :to WHERE account = :from")
    suspend fun renameAccount(from: String, to: String)
}
