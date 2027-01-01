package com.robin.daytoday.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A single transaction entry. [isIncome] distinguishes money coming in from an
 * expense; amounts are always stored as a positive value.
 *
 * [amountMinor] stores the value in minor units (poisha/cents) so that repeated
 * sums never accumulate floating point error.
 * [dateEpochDay] is [java.time.LocalDate.toEpochDay], which keeps date queries
 * index friendly and timezone independent.
 * [note] holds the purpose/primary label and [description] optional extra details.
 * [importBatch] is empty for manually created entries and records the CSV batch
 * that inserted an entry so re-importing the same file is a no-op.
 * [deletedAt] is null for live entries. Deleting an entry only sets this timestamp
 * (epoch millis) so it can be restored from Trash for 7 days before being purged.
 */
@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val amountMinor: Long,
    val categoryId: Long,
    val note: String = "",
    val dateEpochDay: Long,
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0")
    val isIncome: Boolean = false,
    @ColumnInfo(defaultValue = "''")
    val description: String = "",
    @ColumnInfo(defaultValue = "'Primary Account'")
    val account: String = "Primary Account",
    @ColumnInfo(defaultValue = "''")
    val importBatch: String = "",
    @ColumnInfo(defaultValue = "NULL")
    val deletedAt: Long? = null,
    /** File name under `files/receipts/`, empty when the entry has no receipt photo. */
    @ColumnInfo(defaultValue = "''")
    val receiptPath: String = ""
)
