package com.robin.daytoday.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Expense::class,
        Category::class,
        RecurringExpense::class,
        Account::class,
        Transfer::class,
        CategoryBudget::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun expenseDao(): ExpenseDao
    abstract fun categoryDao(): CategoryDao
    abstract fun recurringDao(): RecurringDao
    abstract fun accountDao(): AccountDao
    abstract fun transferDao(): TransferDao
    abstract fun budgetDao(): BudgetDao

    companion object {

        @Volatile
        private var instance: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `recurring` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`amountMinor` INTEGER NOT NULL, " +
                        "`categoryId` INTEGER NOT NULL, " +
                        "`note` TEXT NOT NULL, " +
                        "`dayOfMonth` INTEGER NOT NULL, " +
                        "`enabled` INTEGER NOT NULL, " +
                        "`lastAddedEpochDay` INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `expenses` ADD COLUMN `isIncome` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `expenses` ADD COLUMN `description` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `expenses` ADD COLUMN `account` TEXT NOT NULL DEFAULT 'Primary Account'")
                db.execSQL("ALTER TABLE `expenses` ADD COLUMN `importBatch` TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Nullable column: NULL means the entry is live, a timestamp means it is in Trash.
                db.execSQL("ALTER TABLE `expenses` ADD COLUMN `deletedAt` INTEGER DEFAULT NULL")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val now = System.currentTimeMillis()
                // Recurring transactions now support income, an account and reminders.
                db.execSQL("ALTER TABLE `recurring` ADD COLUMN `isIncome` INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "ALTER TABLE `recurring` ADD COLUMN `account` TEXT NOT NULL DEFAULT 'Primary Account'"
                )
                db.execSQL("ALTER TABLE `recurring` ADD COLUMN `reminderEnabled` INTEGER NOT NULL DEFAULT 1")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `accounts` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`openingBalanceMinor` INTEGER NOT NULL, " +
                        "`colorArgb` INTEGER NOT NULL, " +
                        "`archived` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_accounts_name` ON `accounts` (`name`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `transfers` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`fromAccount` TEXT NOT NULL, " +
                        "`toAccount` TEXT NOT NULL, " +
                        "`amountMinor` INTEGER NOT NULL, " +
                        "`note` TEXT NOT NULL, " +
                        "`dateEpochDay` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `category_budgets` (" +
                        "`categoryId` INTEGER NOT NULL, " +
                        "`amountMinor` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`categoryId`))"
                )

                // Seed the primary account and one account for every account name
                // already present in the ledger, so balances appear immediately.
                db.execSQL(
                    "INSERT OR IGNORE INTO `accounts` " +
                        "(`name`, `type`, `openingBalanceMinor`, `colorArgb`, `archived`, `createdAt`) " +
                        "VALUES ('Primary Account', 'CASH', 0, ${0xFF1B5E45.toInt()}, 0, $now)"
                )
                db.execSQL(
                    "INSERT OR IGNORE INTO `accounts` " +
                        "(`name`, `type`, `openingBalanceMinor`, `colorArgb`, `archived`, `createdAt`) " +
                        "SELECT DISTINCT `account`, 'OTHER', 0, ${0xFF42A5F5.toInt()}, 0, $now " +
                        "FROM `expenses` WHERE `account` <> '' AND `account` <> 'Primary Account'"
                )
            }
        }

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "daytoday.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { instance = it }
            }

        /** Flushes the WAL so the database file on disk is complete. */
        fun checkpoint() {
            instance?.query("PRAGMA wal_checkpoint(TRUNCATE)", null)?.use { it.moveToFirst() }
        }

        /** Closes and forgets the open database (used by backup/restore). */
        fun close() {
            synchronized(this) {
                instance?.close()
                instance = null
            }
        }
    }
}
