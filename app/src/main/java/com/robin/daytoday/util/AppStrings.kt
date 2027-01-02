package com.robin.daytoday.util

import androidx.compose.runtime.staticCompositionLocalOf
import java.time.LocalDate
import java.time.YearMonth

enum class AppLanguage(val code: String) {
    BENGALI("bn"),
    ENGLISH("en");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: BENGALI
    }
}

/** Current UI language. Provided once at the root so every screen recomposes on change. */
val LocalStrings = staticCompositionLocalOf { AppStrings(AppLanguage.BENGALI) }

/**
 * Tiny in-app localisation layer (Bengali + English). English literals act as
 * keys; [tr] looks them up in the Bengali dictionary and falls back to English
 * when a key is missing. Parameterised phrases and date/number formatting live
 * here too, so screens never hard-code digits or month names.
 */
class AppStrings(val language: AppLanguage) {

    val bengali: Boolean get() = language == AppLanguage.BENGALI

    fun tr(key: String): String = if (bengali) bengaliText[key] ?: key else key

    fun format(key: String, vararg args: String): String = tr(key).format(*args)

    fun num(value: Int): String = num(value.toLong())

    fun num(value: Long): String =
        if (bengali) Money.toBengaliDigits(value.toString()) else value.toString()

    fun money(amountMinor: Long, symbol: String): String =
        Money.format(amountMinor, symbol, bengali)

    fun moneySigned(amountMinor: Long, symbol: String): String =
        Money.formatSigned(amountMinor, symbol, bengali)

    fun percent(value: Int): String = "${num(value)}%"

    fun amountLabel(symbol: String): String = format("Amount (%s)", symbol)

    fun perMonth(amount: String): String = format("%s per month", amount)

    fun dayLabel(day: Int): String = format("Day %s", num(day))

    fun incomePlus(amount: String): String = format("Income +%s", amount)

    fun expenseAmount(amount: String): String = format("Expense %s", amount)

    fun accountType(type: String): String = tr(
        when (type) {
            "CASH" -> "Cash"
            "BANK" -> "Bank"
            "MOBILE" -> "Mobile banking"
            "CARD" -> "Card"
            else -> "Other"
        }
    )

    fun overBudgetCategories(count: Int): String = when {
        bengali -> "${num(count)}টি ক্যাটাগরি বাজেটের বেশি"
        count == 1 -> "1 category over budget"
        else -> "$count categories over budget"
    }

    fun reminderBody(isIncome: Boolean, label: String, amount: String): String = when {
        bengali && isIncome -> "আজ আয় যোগ হবে: $label \u2022 $amount"
        bengali -> "আজ ব্যয় যোগ হবে: $label \u2022 $amount"
        isIncome -> "Income due today: $label \u2022 $amount"
        else -> "Expense due today: $label \u2022 $amount"
    }

    // ------------------------------------------------------------------ counts

    fun resultsCount(count: Int): String = when {
        bengali -> "${num(count)}টি ফলাফল"
        count == 1 -> "1 result"
        else -> "$count results"
    }

    fun entriesCount(count: Int): String = when {
        bengali -> "${num(count)}টি এন্ট্রি"
        count == 1 -> "1 entry"
        else -> "$count entries"
    }

    fun categoryCount(count: Int): String = when {
        bengali -> "${num(count)}টি ক্যাটাগরি"
        count == 1 -> "1 category"
        else -> "$count categories"
    }

    // ------------------------------------------------------------------- dates

    private val monthsFullEn = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    private val monthsShortEn = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    private val weekdaysEn = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    private val monthsFullBn = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )
    private val monthsShortBn = listOf(
        "জানু", "ফেব্রু", "মার্চ", "এপ্রি", "মে", "জুন",
        "জুলা", "আগ", "সেপ্টে", "অক্টো", "নভে", "ডিসে"
    )
    private val weekdaysBn = listOf("সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র", "শনি", "রবি")

    private fun monthsFull() = if (bengali) monthsFullBn else monthsFullEn
    private fun monthsShort() = if (bengali) monthsShortBn else monthsShortEn
    private fun weekdaysShort() = if (bengali) weekdaysBn else weekdaysEn

    /** "December 2026" / "ডিসেম্বর ২০২৬" */
    fun monthYear(month: YearMonth): String =
        "${monthsFull()[month.monthValue - 1]} ${num(month.year)}"

    /** Short chart label: "Dec" / "ডিসে" */
    fun monthShort(month: YearMonth): String = monthsShort()[month.monthValue - 1]

    /** Day separator on Home: Today / Yesterday / "23 Aug, Sat". */
    fun dayHeader(date: LocalDate, today: LocalDate): String = when (date) {
        today -> tr("Today")
        today.minusDays(1) -> tr("Yesterday")
        else -> "${num(date.dayOfMonth)} ${monthsShort()[date.monthValue - 1]}, " +
            weekdaysShort()[date.dayOfWeek.value - 1]
    }

    /** Entry screen date button: "Sat, 23 Aug 2026" / "শনি, ২৩ আগস্ট ২০২৬" */
    fun dateFull(date: LocalDate): String =
        "${weekdaysShort()[date.dayOfWeek.value - 1]}, ${num(date.dayOfMonth)} " +
            "${monthsFull()[date.monthValue - 1]} ${num(date.year)}"

    /** Stats / confirmations: "23 August 2026" / "২৩ আগস্ট ২০২৬" */
    fun dateMedium(date: LocalDate): String =
        "${num(date.dayOfMonth)} ${monthsFull()[date.monthValue - 1]} ${num(date.year)}"

    /** Compact list date: "23 Aug 26" / "২৩ আগ ২৬" */
    fun dateShort(date: LocalDate): String {
        val yy = (date.year % 100).toString().padStart(2, '0')
        return "${num(date.dayOfMonth)} ${monthsShort()[date.monthValue - 1]} ${num(yy.toInt())}"
    }

    // -------------------------------------------------------------- messages

    fun overBudget(amount: String): String = format("Over budget by %s", amount)

    fun leftThisMonth(amount: String): String = format("%s left this month", amount)

    fun importResult(imported: Int, categories: Int): String = if (bengali) {
        "${num(imported)}টি এন্ট্রি ইমপোর্ট হয়েছে, ${num(categories)}টি নতুন ক্যাটাগরি যোগ হয়েছে"
    } else {
        "Imported $imported entries and added $categories categories"
    }

    fun importFailed(reason: String): String =
        if (bengali) "ইমপোর্ট ব্যর্থ: $reason" else "Import failed: $reason"

    fun backupSaved(files: Int): String =
        if (bengali) "ব্যাকআপ সেভ হয়েছে (${num(files)}টি ফাইল)" else "Backup saved ($files files)"

    fun backupFailed(reason: String): String =
        if (bengali) "ব্যাকআপ ব্যর্থ: $reason" else "Backup failed: $reason"

    fun restoreFailed(reason: String): String =
        if (bengali) "রিস্টোর ব্যর্থ: $reason" else "Restore failed: $reason"

    fun movedToTrash(count: Int): String = when {
        bengali -> "${num(count)}টি এন্ট্রি ট্র্যাশে পাঠানো হয়েছে"
        count == 1 -> "1 entry moved to Trash"
        else -> "$count entries moved to Trash"
    }

    fun mergedMessage(source: String, target: String, moved: Int): String =
        if (bengali) {
            "\"$source\" → \"$target\" একীভূত হয়েছে (${num(moved)}টি এন্ট্রি সরানো হয়েছে)"
        } else {
            "Merged \"$source\" into \"$target\" ($moved entries moved)"
        }

    fun deletedCategoryMessage(name: String, moved: Int, target: String): String =
        if (bengali) {
            "\"$name\" মুছে ফেলা হয়েছে; ${num(moved)}টি এন্ট্রি \"$target\"-এ সরানো হয়েছে"
        } else {
            "\"$name\" deleted; $moved entries moved to \"$target\""
        }

    fun deleteCategoryQuestion(name: String): String =
        if (bengali) "\"$name\" মুছবেন?" else "Delete \"$name\"?"

    fun deleteCategoryWarning(name: String, target: String): String =
        format("Deleting \"%s\" moves its entries to \"%s\".", name, target)

    fun mergeIntoTitle(name: String): String =
        if (bengali) "\"$name\" কোন ক্যাটাগরিতে একীভূত করবেন?" else "Merge \"$name\" into…"

    fun mergeConfirm(source: String, target: String, moved: Int): String =
        if (bengali) {
            "\"$source\"-এর ${num(moved)}টি এন্ট্রি \"$target\"-এ চলে যাবে এবং \"$source\" মুছে যাবে।"
        } else {
            "$moved entries from \"$source\" will move to \"$target\" and \"$source\" will be deleted."
        }

    fun emptyTrashConfirm(count: Int): String =
        if (bengali) {
            "ট্র্যাশের ${num(count)}টি এন্ট্রি স্থায়ীভাবে মুছে যাবে।"
        } else {
            "All $count entries in Trash will be permanently deleted."
        }

    /** Remaining time before a trashed entry is purged: "7 days left" / "৭ দিন বাকি". */
    fun trashTimeLeft(deletedAt: Long, now: Long = System.currentTimeMillis()): String {
        val remaining = deletedAt + TRASH_WINDOW_MILLIS - now
        if (remaining <= 0L) return tr("Deletes today")
        val days = ((remaining + DAY_MILLIS - 1) / DAY_MILLIS).toInt().coerceAtLeast(1)
        return when {
            bengali -> "${num(days)} দিন বাকি"
            days == 1 -> "1 day left"
            else -> "$days days left"
        }
    }

    fun weekdayShort(dayOfWeek: Int): String = weekdaysShort()[dayOfWeek - 1]

    // ------------------------------------------------------- smart insights (v2.0)

    fun insightChange(percent: Int, more: Boolean): String = when {
        bengali && more -> "গত মাসের চেয়ে ${num(percent)}% বেশি খরচ"
        bengali -> "গত মাসের চেয়ে ${num(percent)}% কম খরচ"
        more -> "Spent $percent% more than last month"
        else -> "Spent $percent% less than last month"
    }

    fun insightNoPrevSpending(): String =
        if (bengali) "গত মাসে কোনো খরচ ছিল না" else "No spending recorded last month"

    fun insightNoSpending(): String =
        if (bengali) "এই মাসে এখনো কোনো খরচ হয়নি" else "No spending this month yet"

    fun insightSavingsRate(percent: Int): String =
        if (bengali) "আয়ের ${num(percent)}% সঞ্চয় হয়েছে"
        else "Saved $percent% of income"

    fun insightOverspent(percent: Int): String =
        if (bengali) "আয়ের চেয়ে ${num(percent)}% বেশি খরচ"
        else "Spent $percent% more than income"

    fun insightNoIncome(): String =
        if (bengali) "এই মাসে কোনো আয় যোগ হয়নি" else "No income recorded this month"

    fun insightTopCategory(name: String, percent: Int): String =
        if (bengali) "সবচেয়ে বেশি খরচ: $name (${num(percent)}%)"
        else "Top category: $name ($percent%)"

    fun insightNoSpendDays(days: Int, total: Int): String = when {
        bengali -> "খরচ ছাড়া ${num(days)}টি দিন (${num(total)}টির মধ্যে)"
        days == 1 -> "1 no-spend day of $total"
        else -> "$days no-spend days of $total"
    }

    fun insightProjected(amount: String): String =
        if (bengali) "মাসশেষে আনুমানিক খরচ: $amount"
        else "Projected month-end spend: $amount"

    private companion object {
        const val DAY_MILLIS = 24L * 60L * 60L * 1000L
        const val TRASH_WINDOW_MILLIS = 7L * DAY_MILLIS
    }
}

private val bengaliText: Map<String, String> = mapOf(
    // Navigation and common words
    "Home" to "হোম",
    "Stats" to "পরিসংখ্যান",
    "Settings" to "সেটিংস",
    "Back" to "ফিরে যান",
    "Cancel" to "বাতিল",
    "OK" to "ঠিক আছে",
    "Save" to "সংরক্ষণ",
    "Delete" to "মুছুন",
    "Add" to "যোগ করুন",
    "Change" to "পরিবর্তন",
    "Set" to "ঠিক করুন",
    "Import" to "ইমপোর্ট",
    "Export" to "এক্সপোর্ট",
    "Backup" to "ব্যাকআপ",
    "Restore" to "ফিরিয়ে আনুন",
    "Unknown" to "অজানা",
    "Undo" to "ফিরিয়ে আনুন",
    "Open" to "খুলুন",
    "Reset" to "রিসেট",
    "All" to "সব",
    "Clear" to "মুছুন",
    "From" to "শুরু",
    "To" to "শেষ",
    "Edit" to "সম্পাদনা",
    "Type" to "ধরন",
    "Amount range" to "পরিমাণের সীমা",

    // Home
    "Expenses" to "আয় ও ব্যয়",
    "Search expenses" to "লেনদেন খুঁজুন",
    "Add expense" to "ব্যয় যোগ করুন",
    "Add income" to "আয় যোগ করুন",
    "Previous month" to "আগের মাস",
    "Next month" to "পরের মাস",
    "Balance" to "ব্যালেন্স",
    "Income" to "আয়",
    "Expense" to "ব্যয়",
    "Today" to "আজ",
    "Yesterday" to "গতকাল",
    "Entries" to "এন্ট্রি",
    "Top categories" to "শীর্ষ ক্যাটাগরি",
    "Set a monthly budget" to "মাসিক বাজেট ঠিক করুন",
    "Monthly budget" to "মাসিক বাজেট",
    "Over budget by %s" to "বাজেটের চেয়ে %s বেশি",
    "%s left this month" to "এই মাসে %s বাকি",
    "No expenses this month" to "এই মাসে কোনো লেনদেন নেই",
    "Tap + to add your first entry" to "+ চেপে প্রথম এন্ট্রি যোগ করুন",

    // Entry
    "Edit income" to "আয় সম্পাদনা",
    "Edit expense" to "ব্যয় সম্পাদনা",
    "New income" to "নতুন আয়",
    "New expense" to "নতুন ব্যয়",
    "Amount" to "টাকার পরিমাণ",
    "Purpose / note (optional)" to "উদ্দেশ্য / নোট (ঐচ্ছিক)",
    "Details (optional)" to "বিস্তারিত (ঐচ্ছিক)",
    "Account" to "অ্যাকাউন্ট",
    "Account name (e.g. Cash, bKash)" to "অ্যাকাউন্টের নাম (যেমন ক্যাশ, বিকাশ)",
    "Save changes" to "পরিবর্তন সংরক্ষণ করুন",
    "Delete this entry?" to "এই এন্ট্রি মুছে ফেলবেন?",
    "It will move to Trash and can be restored within 7 days." to
        "এটি ট্র্যাশে যাবে এবং ৭ দিনের মধ্যে ফিরিয়ে আনা যাবে।",
    "Enter an amount greater than zero" to "শূন্যের বেশি পরিমাণ লিখুন",
    "Pick a category" to "একটি ক্যাটাগরি বাছুন",
    "Entry moved to Trash" to "এন্ট্রি ট্র্যাশে পাঠানো হয়েছে",

    // Stats
    "Statistics" to "পরিসংখ্যান",
    "Total spent" to "মোট ব্যয়",
    "Avg/active day" to "সক্রিয় দিনের গড়",
    "Highest spending day" to "সর্বোচ্চ ব্যয়ের দিন",
    "Daily trend" to "দৈনিক ধারা",
    "By category" to "ক্যাটাগরি অনুযায়ী",
    "Others" to "অন্যান্য",
    "spent" to "ব্যয়",

    // Search
    "Search & filter" to "খুঁজুন ও ফিল্টার",
    "Search notes, category, account" to "নোট, ক্যাটাগরি, অ্যাকাউন্ট খুঁজুন",
    "This month" to "এই মাস",
    "Last 30 days" to "শেষ ৩০ দিন",
    "This year" to "এই বছর",
    "All time" to "সব সময়",
    "Min amount" to "সর্বনিম্ন টাকা",
    "Max amount" to "সর্বোচ্চ টাকা",
    "Accounts" to "অ্যাকাউন্ট",
    "All accounts" to "সব অ্যাকাউন্ট",
    "No results found" to "কোনো ফলাফল নেই",
    "Income +%s" to "আয় +%s",
    "Expense %s" to "ব্যয় %s",

    // Recurring
    "Recurring expenses" to "নিয়মিত ব্যয়",
    "Add recurring expense" to "নিয়মিত ব্যয় যোগ করুন",
    "Bills, rent and subscriptions are added automatically on the chosen day each month." to
        "বিল, ভাড়া ও সাবস্ক্রিপশন প্রতি মাসে নির্বাচিত দিনে অটোমেটিক যোগ হবে।",
    "Nothing scheduled yet. Tap + to add rent, internet or a subscription." to
        "এখনো কিছু নেই। ভাড়া, ইন্টারনেট বা সাবস্ক্রিপশন যোগ করতে + চাপুন।",
    "New recurring expense" to "নতুন নিয়মিত ব্যয়",
    "Edit recurring expense" to "নিয়মিত ব্যয় সম্পাদনা",
    "Amount (%s)" to "পরিমাণ (%s)",
    "Day of month (1-28)" to "মাসের দিন (১-২৮)",
    "Note (optional)" to "নোট (ঐচ্ছিক)",
    "Enter an amount" to "পরিমাণ লিখুন",
    "Day must be between 1 and 28" to "দিন ১ থেকে ২৮-এর মধ্যে হতে হবে",
    "Category" to "ক্যাটাগরি",
    "Day %s" to "দিন %s",

    // Settings
    "Budget" to "বাজেট",
    "%s per month" to "মাসে %s",
    "Not set" to "ঠিক করা হয়নি",
    "Currency" to "মুদ্রা",
    "Language" to "ভাষা",
    "Automation" to "অটোমেশন",
    "Rent, bills and subscriptions" to "ভাড়া, বিল ও সাবস্ক্রিপশন",
    "Open recurring expenses" to "নিয়মিত ব্যয় খুলুন",
    "Data" to "ডেটা",
    "Import Day to Day Expenses CSV" to "Day to Day Expenses CSV ইমপোর্ট",
    "Categories auto-created; re-importing same file is skipped" to
        "ক্যাটাগরি অটো তৈরি হবে; একই ফাইল আবার দিলে বাদ যাবে",
    "Export transactions as CSV" to "লেনদেন CSV হিসেবে এক্সপোর্ট",
    "Backup database" to "ডেটাবেস ব্যাকআপ",
    "Save to Drive, SD card or storage" to "Drive, SD কার্ড বা স্টোরেজে সেভ করুন",
    "Restore from backup" to "ব্যাকআপ থেকে ফিরিয়ে আনুন",
    "App restarts after restoring" to "ফিরিয়ে আনার পর অ্যাপ রিস্টার্ট হবে",
    "Trash" to "ট্র্যাশ",
    "Keep entries for 7 days" to "এন্ট্রি ৭ দিন রাখা হয়",
    "Empty" to "খালি",
    "Recently deleted" to "সম্প্রতি মুছে ফেলা",
    "Delete all transactions" to "সব লেনদেন মুছুন",
    "Categories" to "ক্যাটাগরি",
    "Choose category" to "ক্যাটাগরি বাছুন",
    "default" to "ডিফল্ট",
    "Add category" to "নতুন ক্যাটাগরি",
    "Search categories" to "ক্যাটাগরি খুঁজুন",
    "No categories found" to "কোনো ক্যাটাগরি পাওয়া যায়নি",
    "Try a different name." to "অন্য নাম দিয়ে খুঁজে দেখুন।",
    "Clear search" to "সার্চ মুছুন",
    "Add, edit, merge or delete" to "যোগ, সম্পাদনা, একীভূত বা মুছে ফেলা",
    "Open categories" to "ক্যাটাগরি খুলুন",
    "New category" to "নতুন ক্যাটাগরি",
    "Edit category" to "ক্যাটাগরি সম্পাদনা",
    "Name" to "নাম",
    "Emoji" to "ইমোজি",
    "Emoji (optional)" to "ইমোজি (ঐচ্ছিক)",
    "Color" to "রঙ",
    "Category name is required" to "ক্যাটাগরির নাম দিন",
    "A category with this name already exists" to "এই নামে একটি ক্যাটাগরি আগেই আছে",
    "Delete category?" to "ক্যাটাগরি মুছবেন?",
    "Merge category" to "ক্যাটাগরি একীভূত করুন",
    "Merge" to "একীভূত করুন",
    "Merge into" to "যেটিতে একীভূত হবে",
    "Delete all transactions?" to "সব লেনদেন মুছবেন?",
    "Every expense and income entry will move to Trash. Categories stay." to
        "সব আয়-ব্যয়ের এন্ট্রি ট্র্যাশে চলে যাবে। ক্যাটাগরি থেকে যাবে।",
    "Delete all" to "সব মুছুন",
    "This file was already imported earlier" to "এই ফাইল আগেই ইমপোর্ট করা হয়েছে",
    "Leave empty to remove the budget." to "বাজেট বাদ দিতে খালি রাখুন।",
    "Deleting \"%s\" moves its entries to \"%s\"." to
        "\"%s\" মুছে ফেললে এর এন্ট্রিগুলো \"%s\"-এ চলে যাবে।",

    // Trash
    "Empty trash" to "ট্র্যাশ খালি করুন",
    "Delete forever" to "স্থায়ীভাবে মুছুন",
    "Delete forever?" to "স্থায়ীভাবে মুছবেন?",
    "This entry will be permanently deleted." to "এই এন্ট্রি স্থায়ীভাবে মুছে যাবে।",
    "Empty trash?" to "ট্র্যাশ খালি করবেন?",
    "Trash is empty" to "ট্র্যাশ খালি",
    "Entries you delete stay here for 7 days." to "মুছে ফেলা এন্ট্রি ৭ দিন এখানে থাকে।",
    "Deletes today" to "আজই মুছে যাবে",
    "Entry restored" to "এন্ট্রি ফিরিয়ে আনা হয়েছে",
    "Entry deleted permanently" to "এন্ট্রি স্থায়ীভাবে মুছে ফেলা হয়েছে",
    "Trash emptied" to "ট্র্যাশ খালি করা হয়েছে",

    // Accounts & transfers
    "Add account" to "অ্যাকাউন্ট যোগ করুন",
    "New account" to "নতুন অ্যাকাউন্ট",
    "Edit account" to "অ্যাকাউন্ট সম্পাদনা",
    "Account name" to "অ্যাকাউন্টের নাম",
    "Account name is required" to "অ্যাকাউন্টের নাম দিন",
    "An account with this name already exists" to "এই নামে একটি অ্যাকাউন্ট আগেই আছে",
    "Account type" to "অ্যাকাউন্টের ধরন",
    "Accounts & transfers" to "অ্যাকাউন্ট ও ট্রান্সফার",
    "Balances, transfers between accounts" to "ব্যালেন্স ও অ্যাকাউন্টের মধ্যে ট্রান্সফার",
    "Total balance" to "মোট ব্যালেন্স",
    "Transfer money" to "টাকা ট্রান্সফার করুন",
    "Recent transfers" to "সাম্প্রতিক ট্রান্সফার",
    "No transfers yet" to "এখনো কোনো ট্রান্সফার নেই",
    "From account" to "যে অ্যাকাউন্ট থেকে",
    "To account" to "যে অ্যাকাউন্টে",
    "Pick an account" to "একটি অ্যাকাউন্ট বাছুন",
    "Same account selected twice" to "একই অ্যাকাউন্ট দুবার নির্বাচন করা হয়েছে",
    "Transfer saved" to "ট্রান্সফার সংরক্ষিত হয়েছে",
    "Transfer deleted" to "ট্রান্সফার মুছে ফেলা হয়েছে",
    "Delete transfer?" to "ট্রান্সফার মুছবেন?",
    "This transfer will be permanently deleted." to "এই ট্রান্সফার স্থায়ীভাবে মুছে যাবে।",
    "Delete account?" to "অ্যাকাউন্ট মুছবেন?",
    "Only accounts without entries or transfers can be deleted." to
        "শুধু এন্ট্রি বা ট্রান্সফার নেই এমন অ্যাকাউন্ট মুছে ফেলা যায়।",
    "Account deleted" to "অ্যাকাউন্ট মুছে ফেলা হয়েছে",
    "Primary account cannot be deleted" to "প্রধান অ্যাকাউন্ট মুছে ফেলা যায় না",
    "Cannot delete: account has entries or transfers" to
        "মুছতে পারা যায়নি: অ্যাকাউন্টে এন্ট্রি বা ট্রান্সফার আছে",
    "Opening balance (%s)" to "প্রারম্ভিক ব্যালেন্স (%s)",
    "Opening balance is included in the total." to "প্রারম্ভিক ব্যালেন্স মোটের সাথে যোগ হয়।",
    "Cash" to "ক্যাশ",
    "Bank" to "ব্যাংক",
    "Mobile banking" to "মোবাইল ব্যাংকিং",
    "Card" to "কার্ড",
    "Other" to "অন্যান্য",

    // Budgets
    "Budgets" to "বাজেট",
    "Category budgets" to "ক্যাটাগরি বাজেট",
    "Set monthly limits per category" to "প্রতি ক্যাটাগরিতে মাসিক সীমা ঠিক করুন",
    "Tap a category to set its monthly limit" to "মাসিক সীমা ঠিক করতে ক্যাটাগরিতে চাপুন",
    "Budgeted %s of %s" to "বাজেট %s \u2022 খরচ %s",
    "%s of %s" to "%s / %s",
    "%s spent" to "%s ব্যয় হয়েছে",
    "Leave empty to remove this category budget." to
        "এই ক্যাটাগরি বাজেট বাদ দিতে খালি রাখুন।",

    // Reports
    "Report" to "রিপোর্ট",
    "Monthly" to "মাসিক",
    "Yearly" to "বার্ষিক",
    "Monthly report" to "মাসিক রিপোর্ট",
    "Yearly report" to "বার্ষিক রিপোর্ট",
    "Month by month" to "মাস অনুযায়ী",
    "Year by year" to "বছর অনুযায়ী",
    "Expense by category" to "ক্যাটাগরি অনুযায়ী ব্যয়",
    "Net" to "নিট",
    "Net balance" to "নিট ব্যালেন্স",
    "Summary" to "সারসংক্ষেপ",
    "Period" to "সময়কাল",
    "Account balances" to "অ্যাকাউন্টের ব্যালেন্স",
    "Export PDF" to "PDF এক্সপোর্ট",
    "Export Excel" to "Excel এক্সপোর্ট",
    "Report export failed: %s" to "রিপোর্ট এক্সপোর্ট ব্যর্থ: %s",

    // App lock
    "Security" to "নিরাপত্তা",
    "App lock" to "অ্যাপ লক",
    "PIN protects the app when opened" to "খোলার সময় PIN অ্যাপকে সুরক্ষিত রাখে",
    "Off" to "বন্ধ",
    "Set PIN" to "PIN ঠিক করুন",
    "Fingerprint unlock" to "ফিঙ্গারপ্রিন্ট আনলক",
    "Use fingerprint instead of typing the PIN" to
        "PIN না লিখে ফিঙ্গারপ্রিন্ট ব্যবহার করুন",
    "Unlock Day to Day" to "Day to Day আনলক করুন",
    "Use your fingerprint" to "আপনার ফিঙ্গারপ্রিন্ট ব্যবহার করুন",
    "Use PIN" to "PIN ব্যবহার করুন",
    "Enter PIN to unlock" to "আনলক করতে PIN লিখুন",
    "PIN" to "PIN",
    "Wrong PIN" to "ভুল PIN",
    "Unlock" to "আনলক",
    "Unlock with fingerprint" to "ফিঙ্গারপ্রিন্ট দিয়ে আনলক",
    "Change PIN" to "PIN পরিবর্তন",
    "Current PIN" to "বর্তমান PIN",
    "New PIN (4-6 digits)" to "নতুন PIN (৪-৬ সংখ্যা)",
    "Confirm new PIN" to "নতুন PIN নিশ্চিত করুন",
    "A new PIN is required when the app is opened again." to
        "অ্যাপ আবার খুললে নতুন PIN লাগবে।",
    "Enter current PIN" to "বর্তমান PIN লিখুন",
    "PIN must be 4 to 6 digits" to "PIN ৪ থেকে ৬ সংখ্যার হতে হবে",
    "PINs do not match" to "PIN দুইবার এক হয়নি",
    "Wrong current PIN" to "বর্তমান PIN ভুল",
    "Remove lock" to "লক সরান",
    "App lock enabled" to "অ্যাপ লক চালু হয়েছে",
    "App lock removed" to "অ্যাপ লক সরানো হয়েছে",
    "PIN changed" to "PIN পরিবর্তন হয়েছে",

    // Auto backup
    "Auto backup" to "অটো-ব্যাকআপ",
    "Automatic backup" to "স্বয়ংক্রিয় ব্যাকআপ",
    "Daily local copy, newest 7 kept" to "প্রতিদিন স্থানীয় কপি, সর্বশেষ ৭টি রাখা হয়",
    "Daily" to "প্রতিদিন",
    "Weekly" to "সাপ্তাহিক",
    "Last backup: %s" to "শেষ ব্যাকআপ: %s",
    "%s backups kept" to "%sটি ব্যাকআপ রাখা আছে",
    "No backups yet" to "এখনো কোনো ব্যাকআপ নেই",
    "Backup now" to "এখনই ব্যাকআপ",

    // Recurring transactions
    "Recurring" to "নিয়মিত",
    "Recurring transactions" to "নিয়মিত লেনদেন",
    "Open recurring transactions" to "নিয়মিত লেনদেন খুলুন",
    "Bills, rent, salary and subscriptions" to "বিল, ভাড়া, বেতন ও সাবস্ক্রিপশন",
    "Add recurring transaction" to "নিয়মিত লেনদেন যোগ করুন",
    "New recurring transaction" to "নতুন নিয়মিত লেনদেন",
    "Edit recurring transaction" to "নিয়মিত লেনদেন সম্পাদনা",
    "Bills, rent, salary and subscriptions are added automatically on the chosen day each month." to
        "বিল, ভাড়া, বেতন ও সাবস্ক্রিপশন প্রতি মাসে নির্বাচিত দিনে স্বয়ংক্রিয়ভাবে যোগ হয়।",
    "Nothing scheduled yet. Tap + to add a bill, rent, salary or a subscription." to
        "এখনো কিছু নেই। বিল, ভাড়া, বেতন বা সাবস্ক্রিপশন যোগ করতে + চাপুন।",
    "Reminder" to "রিমাইন্ডার",
    "Reminder on" to "রিমাইন্ডার চালু",
    "Notify on the chosen day at 9:00" to "নির্বাচিত দিনে সকাল ৯টায় জানানো হবে",
    "Recurring expense due today" to "আজ নিয়মিত ব্যয়ের দিন",
    "Recurring income due today" to "আজ নিয়মিত আয়ের দিন",

    // Planning (v1.5): savings goals and debts
    "Planning" to "পরিকল্পনা",
    "Savings goals" to "সঞ্চয়ের লক্ষ্য",
    "Track progress toward your targets" to "লক্ষ্যের দিকে এগোনো দেখুন",
    "Total saved" to "মোট সঞ্চয়",
    "%s of %s goals completed" to "%s / %sটি লক্ষ্য পূরণ",
    "%s of %s goals" to "%s / %sটি লক্ষ্য",
    "No savings goals yet" to "এখনো কোনো সঞ্চয়ের লক্ষ্য নেই",
    "Tap + to create a goal and start setting money aside." to
        "লক্ষ্য তৈরি করতে + চাপুন এবং টাকা জমাতে শুরু করুন।",
    "Add goal" to "লক্ষ্য যোগ করুন",
    "New goal" to "নতুন লক্ষ্য",
    "Edit goal" to "লক্ষ্য সম্পাদনা",
    "Delete goal" to "লক্ষ্য মুছুন",
    "Goal name" to "লক্ষ্যের নাম",
    "Goal name is required" to "লক্ষ্যের নাম দিন",
    "Target amount (%s)" to "লক্ষ্য পরিমাণ (%s)",
    "Set target date (optional)" to "লক্ষ্য তারিখ (ঐচ্ছিক)",
    "Target date: %s" to "লক্ষ্য তারিখ: %s",
    "Completed" to "অর্জিত",
    "Add money" to "টাকা জমা করুন",
    "Withdraw" to "টাকা তোলুন",
    "Saved so far: %s" to "এখন পর্যন্ত জমা: %s",
    "%s left" to "%s বাকি",
    "Add money to goal" to "লক্ষ্যে টাকা জমা",
    "Withdraw from goal" to "লক্ষ্য থেকে টাকা তোলা",
    "Goal added" to "লক্ষ্য যোগ হয়েছে",
    "Goal updated" to "লক্ষ্য আপডেট হয়েছে",
    "Goal deleted" to "লক্ষ্য মুছে ফেলা হয়েছে",
    "Money added to goal" to "লক্ষ্যে টাকা জমা হয়েছে",
    "Money withdrawn from goal" to "লক্ষ্য থেকে টাকা তোলা হয়েছে",
    "Insufficient saved amount" to "জমা টাকার চেয়ে বেশি তোলা যাবে না",
    "Delete goal?" to "লক্ষ্য মুছবেন?",
    "The goal and its contribution history will be deleted. Account balances are not affected." to
        "লক্ষ্য ও জমার ইতিহাস মুছে যাবে। অ্যাকাউন্টের ব্যালেন্সে কোনো প্রভাব পড়বে না।",
    "Debts & lending" to "ধার-দেনা",
    "Money you lent or borrowed" to "আপনি ধার দিয়েছেন বা নিয়েছেন",
    "Add debt" to "ধার যোগ করুন",
    "New debt" to "নতুন ধার",
    "Edit debt" to "ধার সম্পাদনা",
    "Delete debt" to "ধার মুছুন",
    "Delete debt?" to "ধার মুছবেন?",
    "All payment records will also be deleted. Account balances are not affected." to
        "সব পেমেন্টের হিসাবও মুছে যাবে। অ্যাকাউন্টের ব্যালেন্সে কোনো প্রভাব পড়বে না।",
    "To receive" to "পাব",
    "To repay" to "দেব",
    "Lending and borrowing do not count as income or expense." to
        "ধার দেওয়া-নেওয়া আয় বা ব্যয় হিসেবে গণনা হয় না।",
    "Open debts" to "চলমান",
    "Settled" to "পরিশোধিত",
    "No open debts" to "কোনো চলমান ধার নেই",
    "No settled debts yet" to "এখনো কোনো পরিশোধিত ধার নেই",
    "Tap + to record money you lent or borrowed." to
        "ধার দেওয়া বা নেওয়া টাকা লিখতে + চাপুন।",
    "Debt added" to "ধার যোগ হয়েছে",
    "Debt updated" to "ধার আপডেট হয়েছে",
    "Debt deleted" to "ধার মুছে ফেলা হয়েছে",
    "Payment recorded" to "পেমেন্ট সংরক্ষিত হয়েছে",
    "Payment could not be recorded" to "পেমেন্ট সংরক্ষণ করা যায়নি",
    "Lent" to "ধার দিয়েছি",
    "Borrowed" to "ধার নিয়েছি",
    "I lent (to receive)" to "আমি দিয়েছি (পাব)",
    "I borrowed (to repay)" to "আমি নিয়েছি (দেব)",
    "Person name" to "ব্যক্তির নাম",
    "Person name is required" to "ব্যক্তির নাম লিখুন",
    "Due %s" to "সময়সীমা %s",
    "Due date (optional)" to "পরিশোধের তারিখ (ঐচ্ছিক)",
    "%s of %s paid" to "%s / %s পরিশোধিত",
    "Received money" to "টাকা পেয়েছি",
    "Paid money" to "টাকা দিয়েছি",
    "Record payment" to "পেমেন্ট যোগ করুন",
    "Outstanding: %s" to "বাকি আছে: %s",
    "Amount exceeds remaining" to "বাকি টাকার চেয়ে বেশি হতে পারে না",
    "6-month trend" to "৬ মাসের ধারা",
    "Last 6 months" to "শেষ ৬ মাস",

    // v2.0: receipts, theme, lock timeout, stats calendar & insights, dashboard
    "Appearance" to "থিম",
    "System" to "সিস্টেম",
    "Light" to "লাইট",
    "Dark" to "ডার্ক",
    "Lock after background" to "ব্যাকগ্রাউন্ডে থাকলে লক",
    "Time in background before the app locks again" to
        "অ্যাপ আবার লক হওয়ার আগে ব্যাকগ্রাউন্ডে কতক্ষণ থাকবে",
    "30 sec" to "৩০ সেকেন্ড",
    "1 min" to "১ মিনিট",
    "5 min" to "৫ মিনিট",
    "Immediately" to "সাথে সাথে",
    "Receipt photo (optional)" to "রসিদের ছবি (ঐচ্ছিক)",
    "Receipt photo" to "রসিদের ছবি",
    "Tap the photo to preview" to "বড় করে দেখতে ছবিতে চাপুন",
    "Photo file not found" to "ছবির ফাইল পাওয়া যায়নি",
    "Replace photo" to "ছবি পরিবর্তন",
    "Processing..." to "প্রক্রিয়াকরণ চলছে...",
    "Remove photo" to "ছবি সরান",
    "Add receipt photo" to "রসিদের ছবি যোগ করুন",
    "Could not add photo" to "ছবি যোগ করা যায়নি",
    "Close" to "বন্ধ",
    "Savings" to "সঞ্চয়",
    "Receivable" to "পাব",
    "Payable" to "দেব",
    "Smart insights" to "স্মার্ট বিশ্লেষণ",
    "Spending calendar" to "খরচের ক্যালেন্ডার",
    "Tap a day to see its total" to "দিনের মোট দেখতে সেই দিনে চাপুন",
    "No spending" to "কোনো খরচ নেই",

    // v2.1: yearly trend, EMI calculator, SMS auto entry, monthly goal saving
    "Yearly trend" to "বছরের ধারা",
    "6 months" to "৬ মাস",
    "Save %s per month" to "মাসে %s জমা রাখুন",
    "EMI" to "কিস্তি",
    "EMI calculator" to "ইএমআই ক্যালকুলেটর",
    "Monthly installment and repayment schedule" to "মাসিক কিস্তি ও পরিশোধের সূচি",
    "Monthly EMI" to "মাসিক কিস্তি",
    "Loan amount (%s)" to "ঋণের পরিমাণ (%s)",
    "Annual interest rate (%)" to "বার্ষিক সুদের হার (%)",
    "Tenure (months)" to "মেয়াদ (মাস)",
    "Use 0% or leave empty for an interest-free loan." to
        "সুদমুক্ত ঋণের জন্য ০% দিন বা খালি রাখুন।",
    "Enter loan amount and tenure" to "ঋণের পরিমাণ ও মেয়াদ লিখুন",
    "Enter a valid loan amount, rate and tenure" to
        "সঠিক ঋণের পরিমাণ, সুদের হার ও মেয়াদ লিখুন",
    "Total interest" to "মোট সুদ",
    "Total payable" to "মোট পরিশোধ",
    "Amortization schedule" to "কিস্তির সূচি",
    "Installment %s" to "কিস্তি %s",
    "Principal" to "আসল",
    "Interest" to "সুদ",
    "Remaining" to "বাকি",
    "SMS auto entry" to "SMS থেকে অটো-এন্ট্রি",
    "Bank & mobile banking alerts become entries; everything stays on this phone" to
        "ব্যাংক ও মোবাইল ব্যাংকিংয়ের অ্যালার্ট স্বয়ংক্রিয়ভাবে এন্ট্রি হবে; সব তথ্য এই ফোনেই থাকে",
    "SMS permission is required for auto entry" to "অটো-এন্ট্রির জন্য SMS অনুমতি দিতে হবে"
)
