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
    "default" to "ডিফল্ট",
    "Add category" to "নতুন ক্যাটাগরি",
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
    "Trash emptied" to "ট্র্যাশ খালি করা হয়েছে"
)
