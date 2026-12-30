package com.robin.daytoday.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A template that produces one entry per month on [dayOfMonth]. [isIncome]
 * distinguishes recurring income (salary, rent received) from expenses.
 * [reminderEnabled] schedules a local notification on the due day.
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
    val lastAddedEpochDay: Long = 0L,
    val isIncome: Boolean = false,
    val account: String = Account.DEFAULT_NAME,
    val reminderEnabled: Boolean = true
)
