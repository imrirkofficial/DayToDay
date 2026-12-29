package com.robin.daytoday.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A template that produces one expense per month on [dayOfMonth].
 * [lastAddedEpochDay] prevents the same month being added twice.
 */
@Entity(tableName = "recurring")
data class RecurringExpense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val amountMinor: Long,
    val categoryId: Long,
    val note: String = "",
    val dayOfMonth: Int,
    val enabled: Boolean = true,
    val lastAddedEpochDay: Long = 0L
)
