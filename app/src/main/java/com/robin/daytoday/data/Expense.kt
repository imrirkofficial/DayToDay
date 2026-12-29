package com.robin.daytoday.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A single expense entry.
 *
 * [amountMinor] stores the value in minor units (poisha/cents) so that repeated
 * sums never accumulate floating point error.
 * [dateEpochDay] is [java.time.LocalDate.toEpochDay], which keeps date queries
 * index friendly and timezone independent.
 */
@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val amountMinor: Long,
    val categoryId: Long,
    val note: String = "",
    val dateEpochDay: Long,
    val createdAt: Long = System.currentTimeMillis()
)
