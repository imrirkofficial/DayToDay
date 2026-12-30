package com.robin.daytoday.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A wallet / bank / mobile-banking account. Entries reference accounts by name
 * (the existing [Expense.account] text column), so renaming an account updates
 * the ledger and transfer rows too.
 *
 * [openingBalanceMinor] is the balance before the first tracked entry, in minor
 * units. Current balance = opening + income - expenses + transfers in - out.
 */
@Entity(tableName = "accounts", indices = [Index(value = ["name"], unique = true)])
data class Account(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    /** One of CASH, BANK, MOBILE, CARD, OTHER (display names are localised). */
    val type: String = TYPE_CASH,
    val openingBalanceMinor: Long = 0L,
    val colorArgb: Int = 0xFF1B5E45.toInt(),
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val DEFAULT_NAME = "Primary Account"
        const val TYPE_CASH = "CASH"
        const val TYPE_BANK = "BANK"
        const val TYPE_MOBILE = "MOBILE"
        const val TYPE_CARD = "CARD"
        const val TYPE_OTHER = "OTHER"

        val types = listOf(TYPE_CASH, TYPE_BANK, TYPE_MOBILE, TYPE_CARD, TYPE_OTHER)
    }
}

/** A movement of money between two accounts. Not counted as income or expense. */
@Entity(tableName = "transfers")
data class Transfer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fromAccount: String,
    val toAccount: String,
    val amountMinor: Long,
    val note: String = "",
    val dateEpochDay: Long,
    val createdAt: Long = System.currentTimeMillis()
)

/** Optional monthly spending limit for one category. */
@Entity(tableName = "category_budgets")
data class CategoryBudget(
    @PrimaryKey val categoryId: Long,
    val amountMinor: Long
)
