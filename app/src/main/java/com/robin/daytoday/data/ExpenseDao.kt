package com.robin.daytoday.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {

    // ------------------------------------------------------------- live entries
    // Every query that feeds the UI/export/stats ignores rows in Trash (deletedAt IS NULL).

    @Query("SELECT * FROM expenses WHERE deletedAt IS NULL ORDER BY dateEpochDay DESC, createdAt DESC")
    fun observeAll(): Flow<List<Expense>>

    @Query(
        "SELECT * FROM expenses WHERE deletedAt IS NULL " +
            "AND dateEpochDay BETWEEN :fromDay AND :toDay " +
            "ORDER BY dateEpochDay DESC, createdAt DESC"
    )
    fun observeBetween(fromDay: Long, toDay: Long): Flow<List<Expense>>

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): Expense?

    @Query(
        "SELECT * FROM expenses WHERE deletedAt IS NULL " +
            "AND dateEpochDay BETWEEN :fromDay AND :toDay " +
            "AND (:categoryId = -1 OR categoryId = :categoryId) " +
            "AND (:type = -1 OR isIncome = :type) " +
            "AND (:minMinor = -1 OR amountMinor >= :minMinor) " +
            "AND (:maxMinor = -1 OR amountMinor <= :maxMinor) " +
            "AND (:account = '' OR account = :account) " +
            "AND (:query = '' OR note LIKE '%' || :query || '%' " +
            "OR description LIKE '%' || :query || '%' " +
            "OR account LIKE '%' || :query || '%' " +
            "OR EXISTS (SELECT 1 FROM categories c WHERE c.id = expenses.categoryId " +
            "AND c.name LIKE '%' || :query || '%')) " +
            "ORDER BY dateEpochDay DESC, createdAt DESC"
    )
    fun search(
        fromDay: Long,
        toDay: Long,
        categoryId: Long,
        type: Int,
        minMinor: Long,
        maxMinor: Long,
        account: String,
        query: String
    ): Flow<List<Expense>>

    @Query(
        "SELECT DISTINCT account FROM expenses WHERE deletedAt IS NULL " +
            "AND account <> '' ORDER BY account COLLATE NOCASE ASC"
    )
    fun observeAccounts(): Flow<List<String>>

    @Query("SELECT * FROM expenses WHERE deletedAt IS NULL ORDER BY dateEpochDay ASC, createdAt ASC")
    suspend fun getAllOnce(): List<Expense>

    @Insert
    suspend fun insert(expense: Expense): Long

    @Insert
    suspend fun insertAll(expenses: List<Expense>)

    // Counts trashed rows too: deleting an imported entry must not allow an
    // accidental re-import of the same CSV.
    @Query("SELECT COUNT(*) FROM expenses WHERE importBatch = :batch")
    suspend fun countByImportBatch(batch: String): Int

    @Query("SELECT COUNT(*) FROM expenses WHERE deletedAt IS NULL")
    suspend fun countAll(): Int

    /** Every receipt file name referenced by any row, including trashed ones. */
    @Query("SELECT DISTINCT receiptPath FROM expenses WHERE receiptPath <> ''")
    suspend fun getAllReceiptPaths(): List<String>

    @Update
    suspend fun update(expense: Expense)

    // -------------------------------------------------------------- trash / undo

    @Query(
        "SELECT * FROM expenses WHERE deletedAt IS NOT NULL " +
            "ORDER BY deletedAt DESC, dateEpochDay DESC"
    )
    fun observeTrash(): Flow<List<Expense>>

    @Query("SELECT COUNT(*) FROM expenses WHERE deletedAt IS NOT NULL")
    fun observeTrashCount(): Flow<Int>

    @Query("UPDATE expenses SET deletedAt = :now WHERE id = :id AND deletedAt IS NULL")
    suspend fun softDelete(id: Long, now: Long): Int

    @Query("UPDATE expenses SET deletedAt = :now WHERE deletedAt IS NULL")
    suspend fun softDeleteAll(now: Long): Int

    @Query("UPDATE expenses SET deletedAt = NULL WHERE id = :id")
    suspend fun restoreFromTrash(id: Long)

    @Query("DELETE FROM expenses WHERE id = :id AND deletedAt IS NOT NULL")
    suspend fun deleteForever(id: Long)

    @Query("DELETE FROM expenses WHERE deletedAt IS NOT NULL")
    suspend fun emptyTrash()

    @Query("DELETE FROM expenses WHERE deletedAt IS NOT NULL AND deletedAt < :cutoff")
    suspend fun purgeTrashBefore(cutoff: Long): Int

    // ----------------------------------------------------------------- categories

    @Query("SELECT COUNT(*) FROM expenses WHERE categoryId = :categoryId AND deletedAt IS NULL")
    suspend fun countActiveByCategory(categoryId: Long): Int

    @Query("SELECT COUNT(*) FROM expenses WHERE categoryId = :categoryId")
    suspend fun countByCategory(categoryId: Long): Int

    @Query("UPDATE expenses SET categoryId = :toId WHERE categoryId = :fromId")
    suspend fun reassignCategory(fromId: Long, toId: Long)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()

    // ---------------------------------------------------------- accounts support

    @Query("SELECT DISTINCT account FROM expenses WHERE deletedAt IS NULL AND account <> '' ORDER BY account COLLATE NOCASE ASC")
    suspend fun distinctAccountsOnce(): List<String>

    @Query("SELECT COUNT(*) FROM expenses WHERE account = :account")
    suspend fun countByAccount(account: String): Int

    @Query("UPDATE expenses SET account = :to WHERE account = :from")
    suspend fun renameAccount(from: String, to: String)
}
